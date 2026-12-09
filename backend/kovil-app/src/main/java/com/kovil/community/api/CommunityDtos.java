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
      String photoKey,
      List<ProductTag> products,
      long likeCount,
      long commentCount,
      boolean likedByMe,
      boolean savedByMe,
      boolean mine,
      boolean pinned,
      boolean seed,
      Instant createdAt) {}

  public record CommentView(
      UUID id, String authorName, String body, boolean mine, Instant createdAt) {}

  public record NewPost(String kind, String body, String photoKey, List<UUID> productIds) {}

  /** Operator post (A-21). Seed posts skip the OOTD photo rule; they are staff-written. */
  public record NewSeedPost(
      String kind, String body, String photoKey, List<UUID> productIds, boolean pinned) {}

  public record PinUpdate(boolean pinned) {}

  public record EditPost(String body) {}

  public record NewComment(String body) {}

  public record ReportRequest(String reason) {}

  public record CreatedId(UUID id) {}
}
