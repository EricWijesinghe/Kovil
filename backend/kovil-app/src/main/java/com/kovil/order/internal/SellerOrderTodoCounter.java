package com.kovil.order.internal;

import com.kovil.order.api.SellerOrderTodoQuery;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SellerOrderTodoCounter implements SellerOrderTodoQuery {

  private static final String ORDER_COUNTS =
      "SELECT COUNT(*) FILTER (WHERE status = 'PAID' AND tracking_no IS NULL),"
          + " COUNT(*) FILTER (WHERE status IN ('PAID','PREPARING') AND tracking_no IS NULL),"
          + " COUNT(*) FILTER (WHERE status = 'PREPARING' AND tracking_no IS NULL)"
          + " FROM seller_orders WHERE seller_id = :seller";

  private static final String CANCEL_REQUEST_COUNT =
      "SELECT COUNT(*) FROM order_cancel_request r WHERE r.status = 'PENDING'"
          + " AND EXISTS (SELECT 1 FROM seller_orders so"
          + " WHERE so.order_id = r.order_id AND so.seller_id = :seller)";

  private final JdbcClient jdbc;

  SellerOrderTodoCounter(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  @Transactional(readOnly = true)
  public Counts counts(long sellerId) {
    var orders =
        jdbc.sql(ORDER_COUNTS)
            .param("seller", sellerId)
            .query((rs, n) -> new long[] {rs.getLong(1), rs.getLong(2), rs.getLong(3)})
            .single();
    long cancelRequests =
        jdbc.sql(CANCEL_REQUEST_COUNT).param("seller", sellerId).query(Long.class).single();
    return new Counts(orders[0], orders[1], orders[2], cancelRequests);
  }
}
