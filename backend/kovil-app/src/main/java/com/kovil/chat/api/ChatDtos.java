package com.kovil.chat.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Request and response bodies of the chat endpoints. */
public final class ChatDtos {

  /** Matches the message body length cap in V9890 (char_length up to 2000). */
  public static final int MAX_BODY_LENGTH = 2000;

  /** C-33: at most five photos per message. */
  public static final int MAX_PHOTOS = 5;

  private ChatDtos() {}

  /**
   * Buyer opens (or re-opens) the thread with a seller; product and order are optional card refs.
   */
  /**
   * {@code sellerId} may be left out for a product inquiry (C-31): the thread then goes to the
   * product's seller. One of the two is required.
   */
  public record OpenThreadRequest(Long sellerId, Long productId, UUID orderId) {}

  /** Text, photos, or both. The service rejects a message with neither. */
  public record SendMessageRequest(
      @Size(max = MAX_BODY_LENGTH) String body, @Size(max = MAX_PHOTOS) List<UUID> photoIds) {}

  /**
   * {@code counterpartName} is the seller's shop name for a buyer and the buyer's display name for
   * a seller. {@code lastMessage} is the newest text, translated for the reader (C-32). {@code
   * delayedAt} set means the seller missed the 24-business-hour reply (C-34).
   */
  public record ThreadView(
      UUID id,
      long buyerId,
      long sellerId,
      Long productId,
      UUID orderId,
      Instant lastMessageAt,
      int unreadCount,
      Instant delayedAt,
      String counterpartName,
      String lastMessage,
      Long lastMessageSenderId) {}

  /** A chat photo: the CHAT media id and a short-lived signed URL (null while not READY). */
  public record ChatPhotoView(UUID mediaId, String url) {}

  /**
   * {@code body} is the text the reader sees (translated for the reader when {@code originalBody}
   * is set, C-32). Photos are CHAT uploads readable by the thread members (C-33).
   */
  public record MessageView(
      UUID id,
      UUID threadId,
      long senderId,
      String body,
      String originalBody,
      List<ChatPhotoView> photos,
      Instant createdAt,
      boolean fromAdmin) {}

  /** C-34: Kovil admin reply in an escalated thread. Text only. */
  public record AdminReplyRequest(@NotBlank @Size(max = MAX_BODY_LENGTH) String body) {}
}
