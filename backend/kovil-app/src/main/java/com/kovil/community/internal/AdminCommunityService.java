package com.kovil.community.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityAdminDtos.PostStatus;
import com.kovil.community.api.CommunityAdminDtos.ReportedPost;
import com.kovil.community.api.CommunityAdminDtos.SanctionRequest;
import com.kovil.community.api.CommunityAdminDtos.SanctionView;
import com.kovil.community.api.CommunityAdminDtos.SeedPost;
import com.kovil.community.api.CommunityAdminDtos.SeedPostRequest;
import com.kovil.community.internal.CommunityAdminRepository.Sanction;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.loyalty.api.LoyaltyApi;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff community moderation (A-20) and operator seed posts (A-21). Every write is audited in the
 * caller's transaction. Hiding or deleting a post reclaims its OOTD earn through the loyalty port.
 */
@Service
public class AdminCommunityService {

  static final int REPORT_QUEUE_LIMIT = 100;

  /** Posting restriction length. Suspensions have no expiry and last until lifted. */
  static final Duration RESTRICTION_LENGTH = Duration.ofDays(7);

  static final String KIND_RESTRICTION = "POSTING_RESTRICTION";
  static final String KIND_SUSPENSION = "SUSPENSION";

  private final CommunityRepository repo;
  private final CommunityAdminRepository admin;
  private final CommunityService community;
  private final LoyaltyApi loyalty;
  private final AuditWriter audit;
  private final Clock clock;

  AdminCommunityService(
      CommunityRepository repo,
      CommunityAdminRepository admin,
      CommunityService community,
      LoyaltyApi loyalty,
      AuditWriter audit,
      Clock clock) {
    this.repo = repo;
    this.admin = admin;
    this.community = community;
    this.loyalty = loyalty;
    this.audit = audit;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<ReportedPost> reported() {
    return admin.reported(REPORT_QUEUE_LIMIT).stream()
        .map(
            r ->
                new ReportedPost(
                    r.id(),
                    r.kind(),
                    r.status(),
                    r.reportCount(),
                    r.authorId(),
                    r.excerpt(),
                    r.reasons(),
                    r.createdAt()))
        .toList();
  }

  /** Applies one staff transition and reclaims the OOTD earn when the post leaves the feed. */
  @Transactional
  public PostStatus moderate(Actor actor, UUID postId, PostAction action) {
    PostRef post = repo.postRef(postId).orElseThrow(CommunityErrors::postNotFound);
    String next = action.target(post.status());
    repo.setStatus(post.id(), next);
    if (!"VISIBLE".equals(next)) {
      loyalty.reclaimPostEarn(post.authorId(), post.id());
    }
    audit.append(
        event(actor, "COMMUNITY_POST_" + action.name(), "community_post", postId.toString(), null));
    return new PostStatus(postId, next);
  }

  /**
   * Staff moderation transitions. Hide and delete reclaim the OOTD earn; restore does not re-earn.
   */
  public enum PostAction {
    HIDE,
    RESTORE,
    DELETE;

    public String target(String current) {
      boolean allowed =
          switch (this) {
            case HIDE -> "VISIBLE".equals(current);
            case RESTORE -> "HIDDEN".equals(current);
            case DELETE -> !"DELETED".equals(current);
          };
      if (!allowed) {
        throw CommunityErrors.invalid("Post is " + current + "; this action does not apply");
      }
      return switch (this) {
        case HIDE -> "HIDDEN";
        case RESTORE -> "VISIBLE";
        case DELETE -> "DELETED";
      };
    }
  }

  @Transactional
  public SanctionView restrict(Actor actor, long userId, SanctionRequest req) {
    Instant now = clock.instant();
    String kind = req.kind();
    Instant expires =
        switch (kind) {
          case KIND_RESTRICTION -> now.plus(RESTRICTION_LENGTH);
          case KIND_SUSPENSION -> null;
          default ->
              throw CommunityErrors.invalid("kind must be POSTING_RESTRICTION or SUSPENSION");
        };
    UUID id = Ids.newUuidV7();
    admin.insertSanction(id, userId, kind, req.reason().trim(), actor.userId(), expires);
    audit.append(
        event(actor, "COMMUNITY_SANCTION_ISSUED", "user", String.valueOf(userId), id.toString()));
    return new SanctionView(id, kind, req.reason().trim(), now, expires, null);
  }

  @Transactional
  public void lift(Actor actor, UUID sanctionId) {
    if (!admin.liftSanction(sanctionId, clock.instant())) {
      throw CommunityErrors.invalid("Sanction is not active");
    }
    audit.append(
        event(
            actor, "COMMUNITY_SANCTION_LIFTED", "community_sanction", sanctionId.toString(), null));
  }

  @Transactional(readOnly = true)
  public List<SanctionView> sanctions(long userId) {
    return admin.sanctions(userId).stream().map(AdminCommunityService::view).toList();
  }

  @Transactional(readOnly = true)
  public List<SeedPost> seeds() {
    return admin.seeds().stream()
        .map(s -> new SeedPost(s.id(), s.kind(), s.body(), s.status(), s.pinned(), s.createdAt()))
        .toList();
  }

  /** Posts as the calling operator account. Seeds are flagged so they can be pinned later. */
  @Transactional
  public UUID createSeed(Actor actor, SeedPostRequest req) {
    UUID publicId = community.createPost(actor.userId(), req.toNewPost());
    admin.markSeed(publicId, req.pinned());
    audit.append(
        event(actor, "COMMUNITY_SEED_CREATED", "community_post", publicId.toString(), null));
    return publicId;
  }

  @Transactional
  public void setPinned(Actor actor, UUID postId, boolean pinned) {
    if (!admin.setPinned(postId, pinned)) {
      throw CommunityErrors.postNotFound();
    }
    audit.append(
        event(
            actor,
            pinned ? "COMMUNITY_SEED_PINNED" : "COMMUNITY_SEED_UNPINNED",
            "community_post",
            postId.toString(),
            null));
  }

  private static SanctionView view(Sanction s) {
    return new SanctionView(
        s.id(), s.kind(), s.reason(), s.startsAt(), s.expiresAt(), s.liftedAt());
  }

  private static AuditEvent event(
      Actor actor, String action, String targetType, String targetId, String requestId) {
    return new AuditEvent(
        actor.userId(),
        actor.highestRole().orElse(null),
        action,
        targetType,
        targetId,
        requestId,
        null,
        null);
  }
}
