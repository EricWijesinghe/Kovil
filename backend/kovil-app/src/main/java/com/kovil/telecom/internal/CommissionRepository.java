package com.kovil.telecom.internal;

import com.kovil.shared.id.Ids;
import com.kovil.telecom.api.TelecomDtos.CommissionSummary;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Commission ledger rows. One RECEIVABLE per order, at most one PAYABLE reversal per order. */
@Repository
class CommissionRepository {

  private final JdbcClient jdbc;

  CommissionRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID orderId, UUID partnerId, String direction, long amountKrw) {
    jdbc.sql(
            """
            INSERT INTO telecom_commission (id, order_id, partner_id, direction, amount_krw)
            VALUES (:id, :order, :partner, :direction, :amount)
            ON CONFLICT (order_id, direction) DO NOTHING
            """)
        .param("id", Ids.newUuidV7())
        .param("order", orderId)
        .param("partner", partnerId)
        .param("direction", direction)
        .param("amount", amountKrw)
        .update();
  }

  /** Open (ACCRUED) balances per partner, for the settlement run and the owner summary. */
  List<CommissionSummary> openBalances() {
    return jdbc.sql(
            """
            SELECT p.code AS partner_code,
                   CAST(COALESCE(SUM(CASE WHEN c.direction = 'RECEIVABLE' THEN c.amount_krw END), 0) AS BIGINT)
                     AS receivable_open_krw,
                   CAST(COALESCE(SUM(CASE WHEN c.direction = 'PAYABLE' THEN c.amount_krw END), 0) AS BIGINT)
                     AS payable_open_krw
              FROM telecom_partner p
              LEFT JOIN telecom_commission c ON c.partner_id = p.id AND c.status = 'ACCRUED'
             GROUP BY p.code
             ORDER BY p.code
            """)
        .query(CommissionSummary.class)
        .list();
  }
}
