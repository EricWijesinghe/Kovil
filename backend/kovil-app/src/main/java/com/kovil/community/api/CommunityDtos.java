package com.kovil.community.api;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Wire and service DTOs for the community module. */
public final class CommunityDtos {

  public static final String KIND_OOTD = "OOTD";
  public static final String KIND_QUESTION = "QUESTION";

  /** Question topic chips. Stored as the code, shown as the localized chip label. */
  public static final Set<String> TOPICS = Set.of("SIZE", "STYLING", "SKIN_TYPE", "OTHER");

  /** Report reasons the consumer app offers. Free text is not accepted (trust boundary). */
  public static final Set<String> REPORT_REASONS =
      Set.of("SPAM", "ABUSE", "NUDITY", "FAKE", "STOLEN_PHOTO");

  private CommunityDtos() {}

  /** A product tagged on a post. Only LIVE products can be tagged. */
  public record ProductTag(UUID productId, String title, long priceKrw) {}

  /**
   * {@code translatedFrom} is the author's language when {@code body} was machine-translated for
   * the viewer, otherwise null.
   */
  public record PostView(
      UUID id,
      String kind,
      String topic,
      String authorName,
      String body,
      String photoKey,
      List<ProductTag> products,
      long likeCount,
      long commentCount,
      boolean likedByMe,
      boolean savedByMe,
      boolean mine,
      Instant createdAt,
      String translatedFrom) {}

  public record CommentView(
      UUID id,
      String authorName,
      String body,
      boolean mine,
      Instant createdAt,
      String translatedFrom) {}

  /** {@code lang} is the author's UI language (2-letter), stored for auto-translation. */
  public record NewPost(
      String kind,
      String topic,
      String body,
      String photoKey,
      List<UUID> productIds,
      String lang) {}

  public record EditPost(String body) {}

  public record NewComment(String body, String lang) {}

  public record ReportRequest(String reason) {}

  public record CreatedId(UUID id) {}

  /** Staff moderation queue row: a post with at least one report, any moderation status. */
  public record ReportedPost(
      UUID id,
      String kind,
      String body,
      UUID authorId,
      String status,
      long reportCount,
      Instant createdAt) {}

  public record ModerationRequest(@NotNull ModerationAction action) {}

  /** Staff action on a post. HIDE and DELETE both reclaim points through PostRemoved. */
  public enum ModerationAction {
    HIDE,
    DELETE
  }
}
