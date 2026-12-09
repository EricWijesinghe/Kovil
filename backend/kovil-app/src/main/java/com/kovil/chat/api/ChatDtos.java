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
   * Buyer opens (or re-opens) the thread with the seller of a product. The product is the card
   * pinned to the thread; the order is an optional card ref.
   */
  public record OpenThreadRequest(@NotNull UUID productId, UUID orderId) {}

  public record SendMessageRequest(@NotNull @Size(max = MAX_BODY_LENGTH) String body) {}

  /** Product card pinned to a thread. {@code imageUrl} is null when the product has no image. */
  public record ProductCard(UUID id, String title, String imageUrl) {}

  /**
   * Thread row for the caller. {@code lastMessage} is the caller's view: their own text as written,
   * the other side's text translated when a translation exists.
   */
  public record ThreadView(
      UUID id,
      long buyerId,
      long sellerId,
      String sellerName,
      ProductCard product,
      UUID orderId,
      String lastMessage,
      Instant lastMessageAt,
      int unreadCount) {}

  /** {@code translatedBody} is the copy in the other party's language, or null when none exists. */
  public record MessageView(
      UUID id,
      UUID threadId,
      long senderId,
      String body,
      String translatedBody,
      Instant createdAt) {}
}
