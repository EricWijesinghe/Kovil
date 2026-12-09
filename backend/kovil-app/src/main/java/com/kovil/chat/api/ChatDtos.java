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
   * Buyer opens (or re-opens) the thread with a seller; product and order are optional card refs.
   */
  public record OpenThreadRequest(@NotNull Long sellerId, Long productId, UUID orderId) {}

  public record SendMessageRequest(@NotNull @Size(max = MAX_BODY_LENGTH) String body) {}

  public record ThreadView(
      UUID id,
      long buyerId,
      long sellerId,
      Long productId,
      UUID orderId,
      Instant lastMessageAt,
      int unreadCount,
      /** True once a Kovil admin has joined; the seller UI shows the "Kovil admin" label. */
      boolean adminJoined) {}

  public record MessageView(
      UUID id,
      UUID threadId,
      long senderId,
      String body,
      Instant createdAt,
      /** True when the sender is the Kovil admin that joined this thread. */
      boolean fromAdmin) {}
}
