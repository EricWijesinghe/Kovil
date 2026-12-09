package com.kovil.order.internal;

import com.kovil.chat.api.SellerChatQuery;
import com.kovil.order.api.SellerDashboardSummary;
import com.kovil.seller.api.SellerClaimQuery;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Counts only what the seller's own rows say. The ship deadline is not stored, so there is no
 * due-soon list.
 */
@Service
public class SellerDashboardService {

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
  private final SellerClaimQuery claims;
  private final SellerChatQuery chats;

  SellerDashboardService(JdbcClient jdbc, SellerClaimQuery claims, SellerChatQuery chats) {
    this.jdbc = jdbc;
    this.claims = claims;
    this.chats = chats;
  }

  @Transactional(readOnly = true)
  public SellerDashboardSummary summary(long sellerId) {
    var orders =
        jdbc.sql(ORDER_COUNTS)
            .param("seller", sellerId)
            .query((rs, n) -> new long[] {rs.getLong(1), rs.getLong(2), rs.getLong(3)})
            .single();
    long cancelRequests =
        jdbc.sql(CANCEL_REQUEST_COUNT).param("seller", sellerId).query(Long.class).single();
    return new SellerDashboardSummary(
        orders[0],
        orders[1],
        orders[2],
        cancelRequests,
        claims.openCount(sellerId),
        chats.awaitingReplyCount(sellerId));
  }
}
