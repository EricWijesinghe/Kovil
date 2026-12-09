package com.kovil.community.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Wire and service DTOs for the community module. */
public final class CommunityDtos {

  public static final String KIND_OOTD = "OOTD";
  public static final String KIND_QUESTION = "QUESTION";

  private CommunityDtos() {}

  /** A product tagged on a post. Only LIVE products can be tagged. */
  public record ProductTag(UUID productId, String title, long priceKrw) {}

  public record PostView(
      UUID id,
      String kind,
      String authorName,
      String body,
      String photoUrl,
      List<ProductTag> products,
      long likeCount,
      long commentCount,
      boolean likedByMe,
      boolean savedByMe,
      boolean mine,
      Instant createdAt) {}

  public record CommentView(
      UUID id, String authorName, String body, boolean mine, Instant createdAt) {}

  /** A confirmed purchase the member can tag; purchased products earn OOTD points. */
  public record PurchasedProduct(
      UUID productId, String title, long priceKrw, Instant deliveredAt) {}

  public record NewPost(String kind, String body, UUID photoMediaId, List<UUID> productIds) {}

  public record EditPost(String body) {}

  public record NewComment(String body) {}

  public record ReportRequest(String reason) {}

  /** pointsEarned is what the post's purchase tags were credited with; 0 when none qualified. */
  public record CreatedPost(UUID id, long pointsEarned) {}

  /**
   * pointsEarned is 0 when the daily comment cap was already reached or the post is the author's
   * own.
   */
  public record CreatedComment(UUID id, long pointsEarned) {}
}
