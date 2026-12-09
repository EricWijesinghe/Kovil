package com.kovil.seller.internal;

import com.kovil.seller.api.SellerPenaltyDtos.WarningView;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** seller_penalty ledger: warnings and exposure blocks. */
@Repository
class SellerPenaltyRepository {

  static final String SOLD_OUT = "SOLD_OUT_WARNING";
  static final String RESPONSE_DELAY = "RESPONSE_DELAY_WARNING";
  static final String EXPOSURE_BLOCK = "EXPOSURE_BLOCK";

  /** A seller's sold-out cancels and orders over a window. */
  record SoldOutCount(long sellerId, long soldOut, long orders) {}

  private final JdbcClient jdbc;

  SellerPenaltyRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insertWarning(long sellerId, String kind, Instant at) {
    jdbc.sql("INSERT INTO seller_penalty (seller_user_id, kind, created_at) VALUES (:s, :k, :at)")
        .param("s", sellerId)
        .param("k", kind)
        .param("at", Timestamp.from(at))
        .update();
  }

  void insertExposureBlock(long sellerId, Instant at, Instant until) {
    jdbc.sql(
            """
            INSERT INTO seller_penalty (seller_user_id, kind, created_at, expires_at)
            VALUES (:s, 'EXPOSURE_BLOCK', :at, :until)
            """)
        .param("s", sellerId)
        .param("at", Timestamp.from(at))
        .param("until", Timestamp.from(until))
        .update();
  }

  long countWarnings(long sellerId) {
    return jdbc.sql(
            """
            SELECT count(*) FROM seller_penalty
            WHERE seller_user_id = :s AND kind IN ('SOLD_OUT_WARNING', 'RESPONSE_DELAY_WARNING')
            """)
        .param("s", sellerId)
        .query(Long.class)
        .single();
  }

  boolean hasWarningSince(long sellerId, String kind, Instant since) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM seller_penalty
            WHERE seller_user_id = :s AND kind = :k AND created_at >= :since)
            """)
        .param("s", sellerId)
        .param("k", kind)
        .param("since", Timestamp.from(since))
        .query(Boolean.class)
        .single();
  }

  Instant activeExposureBlockUntil(long sellerId, Instant now) {
    return jdbc.sql(
            """
            SELECT max(expires_at) FROM seller_penalty
            WHERE seller_user_id = :s AND kind = 'EXPOSURE_BLOCK' AND expires_at > :now
            """)
        .param("s", sellerId)
        .param("now", Timestamp.from(now))
        .query((rs, row) -> rs.getTimestamp(1) == null ? null : rs.getTimestamp(1).toInstant())
        .single();
  }

  List<WarningView> warnings(long sellerId, int limit) {
    return jdbc.sql(
            """
            SELECT id, kind, created_at FROM seller_penalty
            WHERE seller_user_id = :s AND kind IN ('SOLD_OUT_WARNING', 'RESPONSE_DELAY_WARNING')
            ORDER BY created_at DESC, id DESC LIMIT :limit
            """)
        .param("s", sellerId)
        .param("limit", limit)
        .query(
            (rs, row) ->
                new WarningView(
                    rs.getLong("id"),
                    rs.getString("kind"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  /** Sold-out cancels against all orders per seller, counted from the seller's order rows. */
  List<SoldOutCount> soldOutCounts(Instant since) {
    return jdbc.sql(
            """
            SELECT so.seller_id,
                   count(*) FILTER (WHERE o.cancel_reason = 'SELLER_SOLD_OUT') AS sold_out,
                   count(*) AS orders
            FROM seller_orders so JOIN orders o ON o.id = so.order_id
            WHERE so.created_at >= :since
            GROUP BY so.seller_id
            """)
        .param("since", Timestamp.from(since))
        .query(
            (rs, row) ->
                new SoldOutCount(
                    rs.getLong("seller_id"), rs.getLong("sold_out"), rs.getLong("orders")))
        .list();
  }
}
