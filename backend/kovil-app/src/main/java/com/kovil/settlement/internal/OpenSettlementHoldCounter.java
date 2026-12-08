package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementHoldQuery;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class OpenSettlementHoldCounter implements SettlementHoldQuery {

  private final JdbcClient jdbc;

  OpenSettlementHoldCounter(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public long openHoldCount(long sellerId) {
    return jdbc.sql(
            "SELECT COUNT(*) FROM payout WHERE seller_id = :seller"
                + " AND status IN ('PROPOSED','APPROVED')")
        .param("seller", sellerId)
        .query(Long.class)
        .single();
  }
}
