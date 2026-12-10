package com.kovil.community.api;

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
      String photoUrl,
      List<ProductTag> products,
      long likeCount,
      long commentCount,
      boolean likedByMe,
      boolean savedByMe,
      boolean mine,
      Instant createdAt,
      String translatedFrom,
      String authorCountry,
      boolean picked,
      /** The author's text, only when body is a translation (the viewer can toggle back). */
      String originalBody) {}

  public record CommentView(
      UUID id,
      String authorName,
      String body,
      boolean mine,
      Instant createdAt,
      String translatedFrom) {}

  /** A confirmed purchase the member can tag; tagging one earns the OOTD reward. */
  public record PurchasedProduct(
      UUID productId, String title, long priceKrw, Instant deliveredAt) {}

  /** {@code lang} is the author's UI language (2-letter), stored for auto-translation. */
  public record NewPost(
      String kind,
      String topic,
      String body,
      UUID photoMediaId,
      List<UUID> productIds,
      String lang) {}

  public record EditPost(String body) {}

  public record NewComment(String body, String lang) {}

  public record ReportRequest(String reason) {}

  /** pointsEarned is what the verified purchase tags were credited with; 0 when none qualified. */
  public record CreatedPost(UUID id, long pointsEarned) {}

  /**
   * pointsEarned is 0 when the daily comment cap was reached or the post is the author's own.
   * pointsToday and dailyCapPoints are the author's comment points today, for the limit notice.
   */
  public record CreatedComment(UUID id, long pointsEarned, long pointsToday, long dailyCapPoints) {}
}
