package com.kovil.chat.api;

/** Read port: seller chat threads whose buyer message is still waiting for a seller reply. */
public interface SellerChatQuery {

  long awaitingReplyCount(long sellerId);
}
