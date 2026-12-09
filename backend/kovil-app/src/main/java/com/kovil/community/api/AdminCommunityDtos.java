package com.kovil.community.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Staff moderation request and view bodies. Reasons are required for every destructive action. */
public final class AdminCommunityDtos {

  private AdminCommunityDtos() {}

  public record ReportedPost(
      UUID postId,
      String kind,
      String body,
      String status,
      long authorId,
      int reportCount,
      String latestReason,
      Instant createdAt) {}

  public record ReasonRequest(@NotBlank @Size(max = 500) String reason) {}

  public record SanctionRequest(
      @NotNull SanctionKind kind, @NotBlank @Size(max = 500) String reason) {}

  public enum SanctionKind {
    POSTING_LIMIT,
    SUSPENSION
  }
}
