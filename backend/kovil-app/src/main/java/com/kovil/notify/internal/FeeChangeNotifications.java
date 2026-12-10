package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.settlement.api.CommissionChanged;
import com.kovil.settlement.api.PaymentFeeChanged;
import java.util.List;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Sellers with live products in the changed category get the new rate and its effective date
 * (SERVICE notice). A payment fee change goes to every live seller.
 */
@Component
class FeeChangeNotifications {

  private static final double BP_PER_PERCENT = 100.0;

  private final NotifyApi notify;
  private final JdbcClient jdbc;

  FeeChangeNotifications(NotifyApi notify, JdbcClient jdbc) {
    this.notify = notify;
    this.jdbc = jdbc;
  }

  @EventListener
  void onCommissionChanged(CommissionChanged event) {
    Map<String, String> vars =
        Map.of(
            "rate", "%.1f".formatted(event.rateBp() / BP_PER_PERCENT),
            "effectiveFrom", event.effectiveFrom().toString());
    for (long sellerId : affectedSellers(event.categoryId())) {
      notify.enqueue(sellerId, NotifyCategory.SERVICE, TemplateKey.COMMISSION_CHANGED, vars);
    }
  }

  @EventListener
  void onPaymentFeeChanged(PaymentFeeChanged event) {
    Map<String, String> vars =
        Map.of(
            "method", event.method(),
            "rate", "%.1f".formatted(event.rateBp() / BP_PER_PERCENT),
            "effectiveFrom", event.effectiveFrom().toString());
    for (long sellerId : affectedSellers(null)) {
      notify.enqueue(sellerId, NotifyCategory.SERVICE, TemplateKey.PAYMENT_FEE_CHANGED, vars);
    }
  }

  private List<Long> affectedSellers(Long categoryId) {
    if (categoryId == null) {
      return jdbc.sql("SELECT DISTINCT seller_id FROM products WHERE status = 'LIVE'")
          .query(Long.class)
          .list();
    }
    return jdbc.sql(
            "SELECT DISTINCT seller_id FROM products WHERE status = 'LIVE' AND category_id = :category")
        .param("category", categoryId)
        .query(Long.class)
        .list();
  }
}
