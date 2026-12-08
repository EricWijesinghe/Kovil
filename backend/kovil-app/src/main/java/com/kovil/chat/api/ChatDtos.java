package com.kovil.chat.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Request and response bodies of the chat endpoints. */
public final class ChatDtos {

  /** Matches the message body CHECK in V1050 (char_length 1..2000). */
  public static final int MAX_BODY_LENGTH = 2000;

  private ChatDtos() {}

  /**
   * Buyer opens (or re-opens) the thread with a seller. Product app passes only {@code productId};
   * the seller is then the product's seller. Product and order are optional card refs.
   */
  public record OpenThreadRequest(Long sellerId, UUID productId, UUID orderId) {}

  public record SendMessageRequest(@NotNull @Size(max = MAX_BODY_LENGTH) String body) {}

  public record ThreadView(
      UUID id,
      long buyerId,
      long sellerId,
      Long productId,
      UUID orderId,
      Instant lastMessageAt,
      int unreadCount) {}

  /**
   * {@code body} is the text the caller should read: the other party's messages are translated to
   * the requested locale. {@code originalBody} is always the text as written; {@code translated} is
   * true when {@code body} differs from it.
   */
  public record MessageView(
      UUID id,
      UUID threadId,
      long senderId,
      String body,
      String originalBody,
      boolean translated,
      Instant createdAt) {}
}
