package com.kovil.community.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Staff community moderation views. Authors appear by public id only. */
public final class CommunityAdminDtos {

  private CommunityAdminDtos() {}

  /** POSTING_RESTRICTED lasts 7 days; SUSPENDED lasts until lifted. */
  public enum RestrictionKind {
    POSTING_RESTRICTED,
    SUSPENDED
  }

  public record ReportedPost(
      UUID postId,
      String kind,
      String status,
      int reportCount,
      String bodyPreview,
      UUID authorId,
      Instant createdAt) {}

  public record RestrictionRequest(
      @NotNull RestrictionKind kind, @NotBlank @Size(max = 500) String reason) {}

  public record RestrictionView(String kind, Instant endsAt) {}

  public record ModerationReasonRequest(@Size(max = 500) String reason) {}

  /** Operator post: Kovil account copy. {@code kind} is OOTD or QUESTION, as for members. */
  public record OperatorPostRequest(
      @NotBlank @Size(max = 20) String kind,
      @NotBlank @Size(max = 2000) String body,
      /**
       * shortcut: at most 20 tagged products per operator post, raise when merchandising needs
       * more.
       */
      @Size(max = 20) List<@NotNull UUID> productIds,
      /** Optional approved COMMUNITY upload by the caller; required for OOTD. */
      UUID photoMediaId,
      boolean pinned) {}

  public record OperatorPostCreated(UUID postId) {}

  public record OperatorPostView(UUID postId, String body, long likeCount, Instant pinnedAt) {}
}
