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

  /** Seller-scoped counts over one window. Sold-out cancels are single-seller orders only. */
  record QualityCounts(long orders, long soldOutCancels, long claims, long openOrders) {}

  /** Sum of seller reply gaps (seconds) and how many replies they cover, in one window. */
  record ResponseTotals(double totalSeconds, long replies) {}

  record WarningRow(String kind, Instant createdAt) {}

  QualityCounts qualityCounts(long userId, Instant since) {
    return jdbc.sql(
            "SELECT (SELECT count(*) FROM seller_orders so WHERE so.seller_id = :uid"
                + " AND so.created_at >= :since) AS orders,"
                + " (SELECT count(*) FROM seller_orders so JOIN orders o ON o.id = so.order_id"
                + " WHERE so.seller_id = :uid AND so.created_at >= :since"
                + " AND o.cancel_reason = 'SELLER_SOLD_OUT') AS sold_out,"
                + " (SELECT count(*) FROM return_request r WHERE r.seller_id = :uid"
                + " AND r.requested_at >= :since) AS claims,"
                + " (SELECT count(*) FROM seller_orders so WHERE so.seller_id = :uid"
                + " AND so.status IN ('PAID','PREPARING','SHIPPED')) AS open_orders")
        .param("uid", userId)
        .param("since", Timestamp.from(since))
        .query(
            (rs, n) ->
                new QualityCounts(
                    rs.getLong("orders"),
                    rs.getLong("sold_out"),
                    rs.getLong("claims"),
                    rs.getLong("open_orders")))
        .single();
  }

  /**
   * Wall-clock gap from the latest buyer message to the seller's next message in the same thread. A
   * seller message that follows another seller message, or opens the window, is not counted.
   */
  ResponseTotals responseTotals(long userId, Instant since) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(gap), 0) AS total_seconds, COUNT(gap) AS replies FROM ("
                + " SELECT EXTRACT(EPOCH FROM (m.created_at - LAG(m.created_at) OVER w)) AS gap,"
                + " m.sender_id, LAG(m.sender_id) OVER w AS prev_sender"
                + " FROM chat_message m JOIN chat_thread t ON t.id = m.thread_id"
                + " WHERE t.seller_id = :uid AND m.created_at >= :since"
                + " WINDOW w AS (PARTITION BY m.thread_id ORDER BY m.seq)) x"
                + " WHERE x.sender_id = :uid AND x.prev_sender <> :uid")
        .param("uid", userId)
        .param("since", Timestamp.from(since))
        .query((rs, n) -> new ResponseTotals(rs.getDouble("total_seconds"), rs.getLong("replies")))
        .single();
  }

  /** Paid-order dispatch facts for the window: payment time and ship time (null until shipped). */
  record DispatchRow(Instant paidAt, Instant shippedAt) {}

  /** Live seller orders in the window that were paid, used for the late-dispatch count. */
  List<DispatchRow> dispatchRows(long userId, Instant since) {
    return jdbc.sql(
            "SELECT o.paid_at, so.shipped_at FROM seller_orders so"
                + " JOIN orders o ON o.id = so.order_id"
                + " WHERE so.seller_id = :uid AND so.created_at >= :since AND o.paid_at IS NOT NULL"
                + " AND so.status IN ('PAID','PREPARING','SHIPPED','DELIVERED','PURCHASE_CONFIRMED')")
        .param("uid", userId)
        .param("since", Timestamp.from(since))
        .query(
            (rs, n) ->
                new DispatchRow(
                    rs.getTimestamp("paid_at").toInstant(),
                    rs.getTimestamp("shipped_at") == null
                        ? null
                        : rs.getTimestamp("shipped_at").toInstant()))
        .list();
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
