package com.kovil.order.internal;

import com.kovil.seller.api.SellerOrderQuery;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class OpenSellerOrderCounter implements SellerOrderQuery {

  private final JdbcClient jdbc;

  OpenSellerOrderCounter(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public long openCount(long sellerId) {
    return jdbc.sql(
            "SELECT COUNT(*) FROM seller_orders WHERE seller_id = :seller"
                + " AND status IN ('PAID','PREPARING','SHIPPED','DELIVERED')")
        .param("seller", sellerId)
        .query(Long.class)
        .single();
  }
}
