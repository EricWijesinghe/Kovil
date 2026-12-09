package com.kovil.chat.internal;

import com.kovil.chat.api.SellerChatQuery;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** reply_due_at is set by a buyer message and cleared when the seller replies. */
@Component
class SellerChatCounter implements SellerChatQuery {

  private final JdbcClient jdbc;

  SellerChatCounter(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public long awaitingReplyCount(long sellerId) {
    return jdbc.sql(
            "SELECT COUNT(*) FROM chat_thread WHERE seller_id = :seller AND reply_due_at IS NOT NULL")
        .param("seller", sellerId)
        .query(Long.class)
        .single();
  }
}
