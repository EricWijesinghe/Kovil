package com.kovil.chat.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Published in the sending transaction; Modulith's event publication registry keeps them durable.
 */
public final class ChatEvents {

  private ChatEvents() {}

  public record ThreadOpened(UUID threadId, long buyerId, long sellerId) {}

  /** The seller missed the 24-business-hour reply window; the seller is told to reply. */
  public record ReplyDeadlineBreached(UUID threadId, long sellerId, Instant breachedAt) {}

  /** First Kovil admin message in a thread: the seller is told an admin joined the chat. */
  public record AdminJoinedChat(UUID threadId, long sellerId, long adminId, Instant joinedAt) {}

  public record MessageSent(
      UUID threadId, UUID messageId, long senderId, long recipientId, Instant sentAt) {}
}
