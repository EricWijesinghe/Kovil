package com.kovil.catalog.internal;

import com.kovil.seller.api.SellerWithdrawalRequested;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Hides a seller's live products the moment a leave request is filed (S-35). */
@Component
class WithdrawalProductHider {

  private final JdbcClient jdbc;

  WithdrawalProductHider(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @EventListener
  void onWithdrawalRequested(SellerWithdrawalRequested event) {
    jdbc.sql(
            """
            UPDATE products SET status = 'PAUSED', version = version + 1, updated_at = now()
            WHERE seller_id = :seller AND status = 'LIVE'
            """)
        .param("seller", event.sellerId())
        .update();
  }
}
