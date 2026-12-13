package com.kovil.seller.internal;

import com.kovil.seller.api.SellerDtos.ApplicationDocument;
import com.kovil.seller.api.SellerDtos.SellerCounts;
import com.kovil.seller.api.SellerDtos.SellerStatus;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to seller_application and seller_profiles. Every query is parameterized. */
@Repository
class SellerRepository {

  private static final String APP_COLUMNS =
      "a.id, a.public_id, a.status, a.review_note, a.submitted_at, a.updated_at, a.user_id,"
          + " a.display_name, a.business_type, a.reg_no_enc, a.reg_no_bidx, a.sales_reg_no_enc,"
          + " a.representative_enc, a.contact_enc, a.road_enc, a.detail_enc, a.postal_enc";

  private static final String PROFILE_COLUMNS =
      "user_id, public_id, shop_name, business_type, reg_no_enc, sales_reg_no_enc, kyc_status,"
          + " tier, payout_status, created_at, representative_enc, contact_enc, road_enc, detail_enc,"
          + " postal_enc";
  private static final String PROFILE_SELECT =
      "SELECT " + PROFILE_COLUMNS + " FROM seller_profiles";

  /** Active suspension from the trust sanction ledger (selling or account). */
  static final String SUSPENDED_NOW =
      "EXISTS (SELECT 1 FROM trust_sanction t WHERE t.subject_user_id = seller_profiles.user_id"
          + " AND t.status = 'ACTIVE' AND t.kind IN ('SELLING_SUSPENSION','ACCOUNT_SUSPENSION')"
          + " AND t.starts_at <= now() AND (t.expires_at IS NULL OR t.expires_at > now()))";

  /** Unexpired exposure block from the seller penalty ledger (S-31). */
  static final String RESTRICTED_NOW =
      "EXISTS (SELECT 1 FROM seller_penalty s WHERE s.seller_user_id = seller_profiles.user_id"
          + " AND s.kind = 'EXPOSURE_BLOCK' AND s.expires_at > now())";

  /** One seller list row with its solution name and derived-status flags. */
  record SellerListRow(
      ProfileRow profile, String solutionName, boolean restricted, boolean suspended) {}

  private final JdbcClient jdbc;

  SellerRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  long insertApplication(SellerFields f) {
    return jdbc.sql(
            """
            INSERT INTO seller_application (public_id, user_id, display_name, business_type,
              reg_no_enc, reg_no_bidx, sales_reg_no_enc, representative_enc, contact_enc,
              road_enc, detail_enc, postal_enc)
            VALUES (:pid, :uid, :name, :type, :reg, :bidx, :sales, :rep, :contact, :road, :detail, :postal)
            RETURNING id
            """)
        .param("pid", f.publicId())
        .param("uid", f.userId())
        .param("name", f.displayName())
        .param("type", f.businessType())
        .param("reg", f.regNoEnc())
        .param("bidx", f.regNoBidx())
        .param("sales", f.salesRegNoEnc())
        .param("rep", f.identity().representative())
        .param("contact", f.identity().contact())
        .param("road", f.identity().road())
        .param("detail", f.identity().detail())
        .param("postal", f.identity().postal())
        .query(Long.class)
        .single();
  }

  Optional<ApplicationRow> findOpenByUser(long userId) {
    return jdbc.sql(
            "SELECT "
                + APP_COLUMNS
                + " FROM seller_application a"
                + " WHERE a.user_id = :uid AND a.status IN ('REQUESTED','VERIFYING')")
        .param("uid", userId)
        .query((rs, n) -> mapApplication(rs))
        .optional();
  }

  /**
   * Replaces the document of this type. One media id per type per applicant. A new upload clears
   * any earlier rejection of that type.
   */
  void upsertDocument(long userId, String docType, UUID mediaId) {
    jdbc.sql(
            """
            INSERT INTO seller_application_document (user_id, doc_type, media_id)
            VALUES (:uid, :type, :media)
            ON CONFLICT (user_id, doc_type)
              DO UPDATE SET media_id = EXCLUDED.media_id, updated_at = now(), status = 'UPLOADED',
                reject_reason = NULL, rejected_by = NULL, rejected_at = NULL
            """)
        .param("uid", userId)
        .param("type", docType)
        .param("media", mediaId)
        .update();
  }

  /** The applicant's uploaded documents with their review state, in a stable order. */
  List<ApplicationDocument> documentsOf(long userId) {
    return jdbc.sql(
            """
            SELECT doc_type, status, reject_reason FROM seller_application_document
             WHERE user_id = :uid ORDER BY doc_type
            """)
        .param("uid", userId)
        .query(
            (rs, n) ->
                new ApplicationDocument(
                    rs.getString("doc_type"),
                    rs.getString("status"),
                    rs.getString("reject_reason")))
        .list();
  }

  /** Marks one uploaded document REJECTED. Returns false when no document of that type exists. */
  boolean rejectDocument(long userId, String docType, String reason, long reviewerId) {
    return jdbc.sql(
                """
                UPDATE seller_application_document
                   SET status = 'REJECTED', reject_reason = :reason, rejected_by = :reviewer,
                       rejected_at = now()
                 WHERE user_id = :uid AND doc_type = :type
                """)
            .param("reason", reason)
            .param("reviewer", reviewerId)
            .param("uid", userId)
            .param("type", docType)
            .update()
        == 1;
  }

  boolean hasRejectedDocument(long userId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM seller_application_document"
                + " WHERE user_id = :uid AND status = 'REJECTED')")
        .param("uid", userId)
        .query(Boolean.class)
        .single();
  }

  Optional<ApplicationRow> findLatestByUser(long userId) {
    return jdbc.sql(
            "SELECT "
                + APP_COLUMNS
                + " FROM seller_application a"
                + " WHERE a.user_id = :uid ORDER BY a.id DESC LIMIT 1")
        .param("uid", userId)
        .query((rs, n) -> mapApplication(rs))
        .optional();
  }

  /** Row lock for the review transaction so two staff cannot decide the same application. */
  Optional<ApplicationRow> lockByPublicId(UUID publicId) {
    return jdbc.sql(
            "SELECT "
                + APP_COLUMNS
                + " FROM seller_application a WHERE a.public_id = :pid FOR UPDATE")
        .param("pid", publicId)
        .query((rs, n) -> mapApplication(rs))
        .optional();
  }

  void updateApplicationStatus(
      long id, SellerApplicationStatus status, long reviewerId, String note) {
    jdbc.sql(
            """
            UPDATE seller_application
               SET status = :status, reviewed_by = :reviewer, review_note = :note, updated_at = now()
             WHERE id = :id
            """)
        .param("status", status.name())
        .param("reviewer", reviewerId)
        .param("note", note)
        .param("id", id)
        .update();
  }

  List<ApplicationRow> pageOpenApplications(long afterId, int limit) {
    return jdbc.sql(
            "SELECT "
                + APP_COLUMNS
                + " FROM seller_application a"
                + " WHERE a.status IN ('REQUESTED','VERIFYING') AND a.id > :after"
                + " ORDER BY a.id LIMIT :limit")
        .param("after", afterId)
        .param("limit", limit)
        .query((rs, n) -> mapApplication(rs))
        .list();
  }

  boolean profileExistsForUser(long userId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM seller_profiles WHERE user_id = :uid)")
        .param("uid", userId)
        .query(Boolean.class)
        .single();
  }

  boolean profileExistsForRegNo(String regNoBidx) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM seller_profiles WHERE reg_no_bidx = :bidx)")
        .param("bidx", regNoBidx)
        .query(Boolean.class)
        .single();
  }

  void insertProfile(SellerFields f, String shopName) {
    jdbc.sql(
            """
            INSERT INTO seller_profiles (user_id, public_id, shop_name, business_type, reg_no_enc,
              reg_no_bidx, sales_reg_no_enc, representative_enc, contact_enc, road_enc, detail_enc,
              postal_enc, status, kyc_status, tier, payout_status, approved_at)
            VALUES (:uid, :pid, :shop, :type, :reg, :bidx, :sales, :rep, :contact, :road, :detail,
              :postal, 'APPROVED', 'L1', 'L1', 'APPROVAL_REQUIRED', now())
            """)
        .param("uid", f.userId())
        .param("pid", f.publicId())
        .param("shop", shopName)
        .param("type", f.businessType())
        .param("reg", f.regNoEnc())
        .param("bidx", f.regNoBidx())
        .param("sales", f.salesRegNoEnc())
        .param("rep", f.identity().representative())
        .param("contact", f.identity().contact())
        .param("road", f.identity().road())
        .param("detail", f.identity().detail())
        .param("postal", f.identity().postal())
        .update();
  }

  Optional<ProfileRow> findProfileByUser(long userId) {
    return jdbc.sql(PROFILE_SELECT + " WHERE user_id = :uid")
        .param("uid", userId)
        .query((rs, n) -> mapProfile(rs))
        .optional();
  }

  /** User id behind an application, so applicants without a seller profile can be reviewed. */
  Optional<Long> applicationUserId(UUID applicationPublicId) {
    return jdbc.sql("SELECT user_id FROM seller_application WHERE public_id = :p")
        .param("p", applicationPublicId)
        .query(Long.class)
        .optional();
  }

  /** Media id of the seller's uploaded KYC document of one type, if any. */
  Optional<UUID> kycDocumentMediaId(long userId, String docType) {
    return jdbc.sql(
            "SELECT media_id FROM seller_application_document WHERE user_id = :u AND doc_type = :d")
        .param("u", userId)
        .param("d", docType)
        .query(UUID.class)
        .optional();
  }

  Optional<ProfileRow> findProfileByPublicId(UUID publicId) {
    return jdbc.sql(PROFILE_SELECT + " WHERE public_id = :pid")
        .param("pid", publicId)
        .query((rs, n) -> mapProfile(rs))
        .optional();
  }

  /** Seller-scoped counts over one window. Sold-out cancels are single-seller orders only. */
  record QualityCounts(long orders, long soldOutCancels, long claims) {}

  record WarningRow(String kind, Instant createdAt) {}

  QualityCounts qualityCounts(long userId, Instant since) {
    return jdbc.sql(
            "SELECT (SELECT count(*) FROM seller_orders so WHERE so.seller_id = :uid"
                + " AND so.created_at >= :since) AS orders,"
                + " (SELECT count(*) FROM seller_orders so JOIN orders o ON o.id = so.order_id"
                + " WHERE so.seller_id = :uid AND so.created_at >= :since"
                + " AND o.cancel_reason = 'SELLER_SOLD_OUT') AS sold_out,"
                + " (SELECT count(*) FROM return_request r WHERE r.seller_id = :uid"
                + " AND r.requested_at >= :since) AS claims")
        .param("uid", userId)
        .param("since", Timestamp.from(since))
        .query(
            (rs, n) ->
                new QualityCounts(
                    rs.getLong("orders"), rs.getLong("sold_out"), rs.getLong("claims")))
        .single();
  }

  /** Newest first, sold-out warnings only. */
  List<WarningRow> recentWarnings(long userId, int limit) {
    return jdbc.sql(
            "SELECT kind, created_at FROM seller_penalty WHERE seller_user_id = :uid"
                + " AND kind = 'SOLD_OUT_WARNING' ORDER BY created_at DESC LIMIT :limit")
        .param("uid", userId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new WarningRow(rs.getString("kind"), rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  int warningCount(long userId) {
    return jdbc.sql(
            "SELECT count(*) FROM seller_penalty WHERE seller_user_id = :uid"
                + " AND kind = 'SOLD_OUT_WARNING'")
        .param("uid", userId)
        .query(Integer.class)
        .single();
  }

  /** Latest exposure block still in force, if any. */
  Optional<Instant> exposureBlockedUntil(long userId) {
    return jdbc.sql(
            "SELECT max(expires_at) FROM seller_penalty WHERE seller_user_id = :uid"
                + " AND kind = 'EXPOSURE_BLOCK' AND expires_at > now()")
        .param("uid", userId)
        .query((rs, n) -> rs.getTimestamp(1))
        .optional()
        .map(ts -> ts == null ? null : ts.toInstant());
  }

  /** Newest first; bounded so one seller's history cannot flood the admin response. */
  List<ApplicationRow> applicationsByUser(long userId, int limit) {
    return jdbc.sql(
            "SELECT "
                + APP_COLUMNS
                + " FROM seller_application a WHERE a.user_id = :uid ORDER BY a.id DESC LIMIT :limit")
        .param("uid", userId)
        .param("limit", limit)
        .query((rs, n) -> mapApplication(rs))
        .list();
  }

  /** Public id of the seller's user account; staff sanctions target users, not sellers. */
  Optional<UUID> userPublicId(long userId) {
    return jdbc.sql("SELECT public_id FROM users WHERE id = :uid")
        .param("uid", userId)
        .query((rs, n) -> rs.getObject("public_id", UUID.class))
        .optional();
  }

  List<ProfileRow> pageProfiles(long afterUserId, int limit) {
    return jdbc.sql(PROFILE_SELECT + " WHERE user_id > :after ORDER BY user_id LIMIT :limit")
        .param("after", afterUserId)
        .param("limit", limit)
        .query((rs, n) -> mapProfile(rs))
        .list();
  }

  /** Seller list page; a null status returns every seller. */
  List<SellerListRow> pageSellerList(long afterUserId, int limit, SellerStatus status) {
    return jdbc.sql(
            "SELECT "
                + PROFILE_COLUMNS
                + ", (SELECT i.solution_name FROM seller_solution_integration i"
                + " WHERE i.seller_user_id = seller_profiles.user_id) AS solution_name,"
                + " "
                + RESTRICTED_NOW
                + " AS restricted, "
                + SUSPENDED_NOW
                + " AS suspended FROM seller_profiles WHERE user_id > :after"
                + statusClause(status)
                + " ORDER BY user_id LIMIT :limit")
        .param("after", afterUserId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new SellerListRow(
                    mapProfile(rs),
                    rs.getString("solution_name"),
                    rs.getBoolean("restricted"),
                    rs.getBoolean("suspended")))
        .list();
  }

  /** Counts of sellers by derived status, plus applications still open. */
  SellerCounts counts() {
    long applications =
        jdbc.sql(
                "SELECT count(*) FROM seller_application WHERE status IN ('REQUESTED','VERIFYING')")
            .query(Long.class)
            .single();
    return jdbc.sql(
            "SELECT count(*) FILTER (WHERE NOT susp AND NOT restr) AS active,"
                + " count(*) FILTER (WHERE restr AND NOT susp) AS restricted,"
                + " count(*) FILTER (WHERE susp) AS suspended"
                + " FROM (SELECT "
                + SUSPENDED_NOW
                + " AS susp, "
                + RESTRICTED_NOW
                + " AS restr FROM seller_profiles) q")
        .query(
            (rs, n) ->
                new SellerCounts(
                    applications,
                    rs.getLong("active"),
                    rs.getLong("restricted"),
                    rs.getLong("suspended")))
        .single();
  }

  /** WHERE fragment for one derived status; suspension wins over a restriction. */
  static String statusClause(SellerStatus status) {
    if (status == null) {
      return "";
    }
    return switch (status) {
      case ACTIVE -> " AND NOT " + SUSPENDED_NOW + " AND NOT " + RESTRICTED_NOW;
      case RESTRICTED -> " AND " + RESTRICTED_NOW + " AND NOT " + SUSPENDED_NOW;
      case SUSPENDED -> " AND " + SUSPENDED_NOW;
    };
  }

  private static ApplicationRow mapApplication(java.sql.ResultSet rs) throws java.sql.SQLException {
    SealedIdentity identity =
        new SealedIdentity(
            rs.getBytes("representative_enc"),
            rs.getBytes("contact_enc"),
            rs.getBytes("road_enc"),
            rs.getBytes("detail_enc"),
            rs.getBytes("postal_enc"));
    SellerFields fields =
        new SellerFields(
            rs.getObject("public_id", UUID.class),
            rs.getLong("user_id"),
            rs.getString("display_name"),
            rs.getString("business_type"),
            rs.getBytes("reg_no_enc"),
            rs.getString("reg_no_bidx"),
            rs.getBytes("sales_reg_no_enc"),
            identity);
    return new ApplicationRow(
        rs.getLong("id"),
        rs.getObject("public_id", UUID.class),
        SellerApplicationStatus.valueOf(rs.getString("status")),
        rs.getString("review_note"),
        instant(rs.getTimestamp("submitted_at")),
        instant(rs.getTimestamp("updated_at")),
        fields);
  }

  private static ProfileRow mapProfile(java.sql.ResultSet rs) throws java.sql.SQLException {
    SealedIdentity identity =
        new SealedIdentity(
            rs.getBytes("representative_enc"),
            rs.getBytes("contact_enc"),
            rs.getBytes("road_enc"),
            rs.getBytes("detail_enc"),
            rs.getBytes("postal_enc"));
    return new ProfileRow(
        rs.getLong("user_id"),
        rs.getObject("public_id", UUID.class),
        rs.getString("shop_name"),
        rs.getString("business_type"),
        rs.getBytes("reg_no_enc"),
        rs.getBytes("sales_reg_no_enc"),
        rs.getString("kyc_status"),
        rs.getString("tier"),
        rs.getString("payout_status"),
        instant(rs.getTimestamp("created_at")),
        identity);
  }

  private static Instant instant(Timestamp ts) {
    return ts.toInstant();
  }
}
