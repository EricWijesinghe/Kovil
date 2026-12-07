package com.kovil.supportassist.internal;

import com.kovil.supportassist.api.SupportAssistDtos.OrderStatusLine;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Status of the caller's own recent orders. Buyer id is always the authenticated user, never a
 * request value. shortcut: reads the order table directly; switch to an order/api facade once the
 * order module exposes one.
 */
@Repository
class OrderStatusRepository {

  private final JdbcClient jdbc;

  OrderStatusRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<OrderStatusLine> recentForBuyer(long buyerId, int limit) {
    return jdbc.sql(
            """
            SELECT order_no, status, total_krw FROM orders
             WHERE buyer_id = :buyer
             ORDER BY created_at DESC
             LIMIT :limit
            """)
        .param("buyer", buyerId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new OrderStatusLine(
                    rs.getString("order_no"), rs.getString("status"), rs.getLong("total_krw")))
        .list();
  }
}
