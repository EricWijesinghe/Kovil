package com.kovil.sellerhome.internal;

import com.kovil.catalog.api.SellerProductCountQuery;
import com.kovil.chat.api.SellerChatQuery;
import com.kovil.order.api.SellerOrderTodoQuery;
import com.kovil.seller.api.SellerClaimQuery;
import com.kovil.sellerhome.api.SellerDashboardSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Counts only what the seller's own rows say, read through each owning module's port. */
@Service
public class SellerDashboardService {

  private final SellerOrderTodoQuery orders;
  private final SellerClaimQuery claims;
  private final SellerChatQuery chats;
  private final SellerProductCountQuery products;

  SellerDashboardService(
      SellerOrderTodoQuery orders,
      SellerClaimQuery claims,
      SellerChatQuery chats,
      SellerProductCountQuery products) {
    this.orders = orders;
    this.claims = claims;
    this.chats = chats;
    this.products = products;
  }

  @Transactional(readOnly = true)
  public SellerDashboardSummary summary(long sellerId) {
    var todo = orders.counts(sellerId);
    return new SellerDashboardSummary(
        todo.newOrders(),
        todo.shipDue(),
        todo.invoiceMissing(),
        todo.cancelRequests(),
        claims.openCount(sellerId),
        chats.awaitingReplyCount(sellerId),
        products.takenDownCount(sellerId));
  }
}
