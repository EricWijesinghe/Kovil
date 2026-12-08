package com.kovil.community.api;

import com.kovil.community.api.CommunityDtos.NewPost;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Staff community console payloads (A-20, A-21). Reporter identities are never returned. */
public final class CommunityAdminDtos {

  private CommunityAdminDtos() {}

  public record ReportedPost(
      UUID id,
      String kind,
      String status,
      long reportCount,
      long authorId,
      String excerpt,
      String reasons,
      Instant createdAt) {}

  public record PostStatus(UUID id, String status) {}

  public record SeedPost(
      UUID id, String kind, String body, String status, boolean pinned, Instant createdAt) {}

  /** Staff seed post. Written as the operator (calling staff) account. */
  public record SeedPostRequest(
      @NotBlank String kind,
      @NotBlank @Size(max = 2000) String body,
      String photoKey,
      List<UUID> productIds,
      boolean pinned) {

    public NewPost toNewPost() {
      return new NewPost(kind, body, photoKey, productIds == null ? List.of() : productIds);
    }
  }

  /** Kind is POSTING_RESTRICTION (7 days) or SUSPENSION (until lifted). */
  public record SanctionRequest(@NotBlank String kind, @NotBlank @Size(max = 500) String reason) {}

  public record SanctionView(
      UUID id, String kind, String reason, Instant startsAt, Instant expiresAt, Instant liftedAt) {}
}
