package com.kovil.seller.internal;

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

  private static final String PROFILE_SELECT =
      "SELECT user_id, public_id, shop_name, business_type, reg_no_enc, sales_reg_no_enc, kyc_status,"
          + " tier, payout_status, created_at, representative_enc, contact_enc, road_enc, detail_enc,"
          + " postal_enc FROM seller_profiles";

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

  /** Replaces the document of this type. One media id per type per applicant. */
  void upsertDocument(long userId, String docType, UUID mediaId) {
    jdbc.sql(
            """
            INSERT INTO seller_application_document (user_id, doc_type, media_id)
            VALUES (:uid, :type, :media)
            ON CONFLICT (user_id, doc_type)
              DO UPDATE SET media_id = EXCLUDED.media_id, updated_at = now()
            """)
        .param("uid", userId)
        .param("type", docType)
        .param("media", mediaId)
        .update();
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

  /** Agreed-at instant when the seller agreed to exactly these versions; empty otherwise. */
  Optional<Instant> findTermsAgreedAt(long userId, String termsVersion, String feeNoticeVersion) {
    return jdbc.sql(
            """
            SELECT agreed_at FROM seller_terms_agreement
             WHERE user_id = :uid AND terms_version = :terms AND fee_notice_version = :fee
            """)
        .param("uid", userId)
        .param("terms", termsVersion)
        .param("fee", feeNoticeVersion)
        .query((rs, n) -> rs.getTimestamp("agreed_at").toInstant())
        .optional();
  }

  void upsertTermsAgreement(
      long userId, String termsVersion, String feeNoticeVersion, boolean marketingOptIn) {
    jdbc.sql(
            """
            INSERT INTO seller_terms_agreement (user_id, terms_version, fee_notice_version,
              marketing_opt_in, agreed_at)
            VALUES (:uid, :terms, :fee, :marketing, now())
            ON CONFLICT (user_id) DO UPDATE SET terms_version = EXCLUDED.terms_version,
              fee_notice_version = EXCLUDED.fee_notice_version,
              marketing_opt_in = EXCLUDED.marketing_opt_in, agreed_at = now()
            """)
        .param("uid", userId)
        .param("terms", termsVersion)
        .param("fee", feeNoticeVersion)
        .param("marketing", marketingOptIn)
        .update();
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

  Optional<ProfileRow> findProfileByPublicId(UUID publicId) {
    return jdbc.sql(PROFILE_SELECT + " WHERE public_id = :pid")
        .param("pid", publicId)
        .query((rs, n) -> mapProfile(rs))
        .optional();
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
