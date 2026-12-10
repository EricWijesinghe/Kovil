package com.kovil.seller.internal;

import com.kovil.seller.api.SellerSalesCounter;
import com.kovil.seller.api.SellerSoldOutRecorder;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/** Records sold-out events and applies the 30-day rate, warning and exposure-block rules. */
@Service
class SellerSoldOutService implements SellerSoldOutRecorder {

  private final JdbcClient jdbc;
  private final SellerSalesCounter sales;
  private final Clock clock;

  SellerSoldOutService(JdbcClient jdbc, SellerSalesCounter sales, Clock clock) {
    this.jdbc = jdbc;
    this.sales = sales;
    this.clock = clock;
  }

  @Override
  public void record(long sellerId, UUID sellerOrderId, String reasonCode) {
    Instant now = clock.instant();
    Instant windowStart = now.minus(SellerPenaltyPolicy.SOLD_OUT_WINDOW);
    jdbc.sql(
            "INSERT INTO seller_sold_out_event (seller_user_id, seller_order_id, reason_code, created_at)"
                + " VALUES (:seller, :group, :reason, :now)")
        .param("seller", sellerId)
        .param("group", sellerOrderId)
        .param("reason", reasonCode)
        .param("now", Timestamp.from(now))
        .update();
    long soldOut =
        jdbc.sql(
                "SELECT COUNT(*) FROM seller_sold_out_event WHERE seller_user_id = :seller"
                    + " AND created_at >= :since")
            .param("seller", sellerId)
            .param("since", Timestamp.from(windowStart))
            .query(Long.class)
            .single();
    long orders = sales.groupsSince(sellerId, windowStart);
    boolean warnedInWindow = penaltyCount(sellerId, "SOLD_OUT_WARNING", windowStart) > 0;
    if (!SellerPenaltyPolicy.warningDue(soldOut, orders, warnedInWindow)) {
      return;
    }
    insertPenalty(sellerId, "SOLD_OUT_WARNING", now, null);
    long warnings = penaltyCount(sellerId, "SOLD_OUT_WARNING", Instant.EPOCH);
    boolean blocked = activeExposureBlock(sellerId, now);
    if (SellerPenaltyPolicy.exposureBlockDue(warnings) && !blocked) {
      insertPenalty(sellerId, "EXPOSURE_BLOCK", now, SellerPenaltyPolicy.exposureBlockedUntil(now));
    }
  }

  private long penaltyCount(long sellerId, String kind, Instant since) {
    return jdbc.sql(
            "SELECT COUNT(*) FROM seller_penalty WHERE seller_user_id = :seller AND kind = :kind"
                + " AND created_at >= :since")
        .param("seller", sellerId)
        .param("kind", kind)
        .param("since", Timestamp.from(since))
        .query(Long.class)
        .single();
  }

  private boolean activeExposureBlock(long sellerId, Instant now) {
    return jdbc.sql(
                "SELECT COUNT(*) FROM seller_penalty WHERE seller_user_id = :seller"
                    + " AND kind = 'EXPOSURE_BLOCK' AND expires_at > :now")
            .param("seller", sellerId)
            .param("now", Timestamp.from(now))
            .query(Long.class)
            .single()
        > 0;
  }

  private void insertPenalty(long sellerId, String kind, Instant now, Instant expiresAt) {
    jdbc.sql(
            "INSERT INTO seller_penalty (seller_user_id, kind, created_at, expires_at)"
                + " VALUES (:seller, :kind, :now, :expires)")
        .param("seller", sellerId)
        .param("kind", kind)
        .param("now", Timestamp.from(now))
        .param("expires", expiresAt == null ? null : Timestamp.from(expiresAt))
        .update();
  }
}
