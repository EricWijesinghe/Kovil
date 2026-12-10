package com.kovil.order.internal;

import com.kovil.seller.api.SellerSalesCounter;
import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class SellerGroupCounter implements SellerSalesCounter {

  private final JdbcClient jdbc;

  SellerGroupCounter(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public long groupsSince(long sellerId, Instant since) {
    return jdbc.sql(
            "SELECT COUNT(*) FROM seller_orders WHERE seller_id = :seller AND created_at >= :since")
        .param("seller", sellerId)
        .param("since", Timestamp.from(since))
        .query(Long.class)
        .single();
  }
}
