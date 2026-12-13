package com.kovil.catalog.internal;

import com.kovil.catalog.api.SellerProductCountQuery;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Same filter as the seller product list with status=TAKEN_DOWN (the DELETED tab). */
@Component
class SellerProductCounter implements SellerProductCountQuery {

  private final JdbcClient jdbc;

  SellerProductCounter(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public long takenDownCount(long sellerId) {
    return jdbc.sql("SELECT COUNT(*) FROM products WHERE seller_id = :seller AND status = :status")
        .param("seller", sellerId)
        .param("status", ProductStatus.TAKEN_DOWN.name())
        .query(Long.class)
        .single();
  }
}
