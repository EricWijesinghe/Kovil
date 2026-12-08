package com.kovil.chat.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Published in the sending transaction; Modulith's event publication registry keeps them durable.
 */
public final class ChatEvents {

  private ChatEvents() {}

  public record ThreadOpened(UUID threadId, long buyerId, long sellerId) {}

  public record MessageSent(
      UUID threadId, UUID messageId, long senderId, long recipientId, Instant sentAt) {}
}
