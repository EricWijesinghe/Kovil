package com.kovil.community.api;

import java.time.Instant;
import java.util.UUID;

/** Staff community moderation bodies. Authors appear as public ids only. */
public final class AdminCommunityDtos {

  private AdminCommunityDtos() {}

  /** One reported post in the staff queue; {@code bodyExcerpt} is the first 200 characters. */
  public record ReportedPost(
      UUID postId,
      String kind,
      String status,
      int reportCount,
      UUID authorId,
      String bodyExcerpt,
      Instant createdAt) {}
}
