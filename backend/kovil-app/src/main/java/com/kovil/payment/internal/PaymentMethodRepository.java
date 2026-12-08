package com.kovil.payment.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL for payment_method_setting and buyer_payment_method_pref. */
@Repository
class PaymentMethodRepository {

  private final JdbcClient jdbc;

  PaymentMethodRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  record Option(String method, Integer pgFeeBp) {}

  /** Enabled methods in sort order, with the PG pass-through fee of their pinned fee policy. */
  List<Option> enabledOptions() {
    return jdbc.sql(
            """
            SELECT s.method, f.pg_pass_through_bp
              FROM payment_method_setting s
              LEFT JOIN fee_policy f ON f.id = s.fee_policy_id
             WHERE s.enabled
             ORDER BY s.sort_order
            """)
        .query((rs, n) -> new Option(rs.getString(1), (Integer) rs.getObject(2)))
        .list();
  }

  boolean isEnabled(String method) {
    return jdbc.sql("SELECT enabled FROM payment_method_setting WHERE method = :m")
        .param("m", method)
        .query(Boolean.class)
        .optional()
        .orElse(false);
  }

  Optional<String> lastUsed(long buyerId) {
    return jdbc.sql("SELECT method FROM buyer_payment_method_pref WHERE buyer_id = :b")
        .param("b", buyerId)
        .query(String.class)
        .optional();
  }

  void saveLastUsed(long buyerId, String method) {
    jdbc.sql(
            """
            INSERT INTO buyer_payment_method_pref (buyer_id, method, updated_at)
            VALUES (:b, :m, now())
            ON CONFLICT (buyer_id) DO UPDATE SET method = EXCLUDED.method, updated_at = now()
            """)
        .param("b", buyerId)
        .param("m", method)
        .update();
  }
}
