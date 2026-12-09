package com.kovil.seller.internal;

import com.kovil.seller.api.SellerNoticeDtos.NoticeView;
import com.kovil.seller.api.SellerNoticeDtos.PenaltyEntry;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to seller_penalty, seller_notice and the seller roster. */
@Repository
class SellerPenaltyRepository {

  static final String SOLD_OUT_REASON = "SELLER_SOLD_OUT";

  /** Orders and sold-out cancellations of one seller in the window. */
  record SoldOutRate(long sellerId, long orders, long soldOut) {}

  private final JdbcClient jdbc;

  SellerPenaltyRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<SoldOutRate> soldOutRates(Instant since) {
    return jdbc.sql(
            """
            SELECT so.seller_id, count(*) AS orders,
                   count(*) FILTER (WHERE o.cancel_reason = :reason
                                      AND o.cancelled_at >= :since) AS sold_out
            FROM seller_orders so JOIN orders o ON o.id = so.order_id
            WHERE o.created_at >= :since
            GROUP BY so.seller_id
            """)
        .param("reason", SOLD_OUT_REASON)
        .param("since", Timestamp.from(since))
        .query(
            (rs, n) ->
                new SoldOutRate(
                    rs.getLong("seller_id"), rs.getLong("orders"), rs.getLong("sold_out")))
        .list();
  }

  boolean warnedSince(long sellerId, Instant since) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM seller_penalty WHERE seller_user_id = :seller
              AND kind = 'SOLD_OUT_WARNING' AND created_at >= :since)
            """)
        .param("seller", sellerId)
        .param("since", Timestamp.from(since))
        .query(Boolean.class)
        .single();
  }

  Optional<Instant> lastBlockAt(long sellerId) {
    Timestamp last =
        jdbc.sql(
                """
                SELECT max(created_at) FROM seller_penalty
                WHERE seller_user_id = :seller AND kind = 'EXPOSURE_BLOCK'
                """)
            .param("seller", sellerId)
            .query((rs, n) -> rs.getTimestamp(1))
            .single();
    return Optional.ofNullable(last).map(Timestamp::toInstant);
  }

  long countWarningsSince(long sellerId, Instant since) {
    return jdbc.sql(
            """
            SELECT count(*) FROM seller_penalty WHERE seller_user_id = :seller
              AND kind = 'SOLD_OUT_WARNING' AND created_at > :since
            """)
        .param("seller", sellerId)
        .param("since", Timestamp.from(since))
        .query(Long.class)
        .single();
  }

  boolean blockActive(long sellerId, Instant now) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM seller_penalty WHERE seller_user_id = :seller
              AND kind = 'EXPOSURE_BLOCK' AND expires_at > :now)
            """)
        .param("seller", sellerId)
        .param("now", Timestamp.from(now))
        .query(Boolean.class)
        .single();
  }

  void insertPenalty(long sellerId, String kind, Instant createdAt, Instant expiresAt) {
    jdbc.sql(
            """
            INSERT INTO seller_penalty (seller_user_id, kind, created_at, expires_at)
            VALUES (:seller, :kind, :createdAt, :expiresAt)
            """)
        .param("seller", sellerId)
        .param("kind", kind)
        .param("createdAt", Timestamp.from(createdAt))
        .param("expiresAt", expiresAt == null ? null : Timestamp.from(expiresAt))
        .update();
  }

  List<PenaltyEntry> history(long sellerId, int limit) {
    return jdbc.sql(
            """
            SELECT kind, created_at, expires_at FROM seller_penalty
            WHERE seller_user_id = :seller ORDER BY created_at DESC, id DESC LIMIT :limit
            """)
        .param("seller", sellerId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new PenaltyEntry(
                    rs.getString("kind"),
                    rs.getTimestamp("created_at").toInstant(),
                    rs.getTimestamp("expires_at") == null
                        ? null
                        : rs.getTimestamp("expires_at").toInstant()))
        .list();
  }

  List<Long> sellerIds() {
    return jdbc.sql("SELECT user_id FROM seller_profiles ORDER BY user_id")
        .query(Long.class)
        .list();
  }

  void insertNotice(UUID id, String kind, BigDecimal ratePercent, Instant effectiveAt) {
    jdbc.sql(
            """
            INSERT INTO seller_notice (id, kind, rate_percent, effective_at)
            VALUES (:id, :kind, :rate, :effectiveAt)
            """)
        .param("id", id)
        .param("kind", kind)
        .param("rate", ratePercent)
        .param("effectiveAt", Timestamp.from(effectiveAt))
        .update();
  }

  List<NoticeView> notices(int limit) {
    return jdbc.sql(
            """
            SELECT id, kind, rate_percent, effective_at, created_at FROM seller_notice
            ORDER BY created_at DESC, id DESC LIMIT :limit
            """)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new NoticeView(
                    rs.getObject("id", UUID.class),
                    rs.getString("kind"),
                    rs.getBigDecimal("rate_percent"),
                    rs.getTimestamp("effective_at").toInstant(),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }
}
