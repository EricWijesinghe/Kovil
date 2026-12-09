package com.kovil.community.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.AdminCommunityDtos.ReportedPost;
import com.kovil.community.api.AdminCommunityDtos.SanctionKind;
import com.kovil.community.api.CommunityEvents.PostRemoved;
import com.kovil.community.internal.CommunityModerationRepository.ReportedPostRow;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff moderation of reported posts and member posting sanctions. Every action is audited. */
@Service
public class CommunityModerationService {

  static final Duration POSTING_LIMIT = Duration.ofDays(7);

  private static final String VISIBLE = "VISIBLE";
  private static final String HIDDEN = "HIDDEN";
  private static final String DELETED = "DELETED";

  private final CommunityRepository posts;
  private final CommunityModerationRepository moderation;
  private final ApplicationEventPublisher events;
  private final AuditWriter audit;
  private final Clock clock;

  CommunityModerationService(
      CommunityRepository posts,
      CommunityModerationRepository moderation,
      ApplicationEventPublisher events,
      AuditWriter audit,
      Clock clock) {
    this.posts = posts;
    this.moderation = moderation;
    this.events = events;
    this.audit = audit;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public CursorPage<ReportedPost> reportedPosts(String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    List<ReportedPostRow> rows =
        moderation.reportedPosts(CommunityErrors.afterId(cursor, Long.MAX_VALUE), size + 1);
    CursorPage<ReportedPostRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(
        page.items().stream().map(CommunityModerationService::view).toList(), page.nextCursor());
  }

  /** Hides the post from the feed and claws back its OOTD points. */
  @Transactional
  public void hide(Actor actor, UUID postId, String reason) {
    PostRef post = anyPost(postId);
    posts.setStatus(post.id(), HIDDEN);
    removed(actor, post, "community.post.hide", reason);
  }

  /** Deletes the post and claws back its OOTD points. Orders and reports are not touched. */
  @Transactional
  public void delete(Actor actor, UUID postId, String reason) {
    PostRef post = anyPost(postId);
    posts.setStatus(post.id(), DELETED);
    removed(actor, post, "community.post.delete", reason);
  }

  @Transactional
  public void restore(Actor actor, UUID postId) {
    PostRef post = anyPost(postId);
    if (!HIDDEN.equals(post.status())) {
      throw CommunityErrors.invalid("Only a hidden post can be restored");
    }
    posts.setStatus(post.id(), VISIBLE);
    audited(actor, "community.post.restore", post.id(), null);
  }

  /** Dismisses the reports on a post and keeps it visible. */
  @Transactional
  public void keep(Actor actor, UUID postId) {
    PostRef post = anyPost(postId);
    moderation.keepPost(post.id());
    audited(actor, "community.post.keep", post.id(), null);
  }

  /**
   * A posting limit runs {@link #POSTING_LIMIT}; a suspension lasts until lifted. One active
   * sanction per member.
   */
  @Transactional
  public void sanction(Actor actor, long userId, SanctionKind kind, String reason) {
    Instant now = clock.instant();
    moderation.liftActive(userId, now);
    Instant expiresAt = kind == SanctionKind.POSTING_LIMIT ? now.plus(POSTING_LIMIT) : null;
    moderation.insertSanction(userId, kind.name(), reason, expiresAt, actor.userId(), now);
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            "community.member.sanction",
            "user",
            String.valueOf(userId),
            null,
            null,
            kind.name() + ":" + reason));
  }

  @Transactional
  public void lift(Actor actor, long userId) {
    if (!moderation.liftActive(userId, clock.instant())) {
      throw ProblemException.notFound("no active community sanction");
    }
    audited(actor, "community.member.lift", null, String.valueOf(userId));
  }

  /** Throws when the member may not write community posts or comments right now. */
  @Transactional(readOnly = true)
  public void requireCanPost(long userId) {
    if (moderation.isRestricted(userId, clock.instant())) {
      throw CommunityErrors.restricted();
    }
  }

  private void removed(Actor actor, PostRef post, String action, String reason) {
    events.publishEvent(new PostRemoved(post.authorId(), post.id()));
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            "community_post",
            String.valueOf(post.id()),
            null,
            null,
            reason));
  }

  private void audited(Actor actor, String action, Long postId, String userId) {
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            postId == null ? "user" : "community_post",
            postId == null ? userId : String.valueOf(postId),
            null,
            null,
            null));
  }

  private PostRef anyPost(UUID postId) {
    return posts
        .postRef(postId)
        .filter(p -> !DELETED.equals(p.status()))
        .orElseThrow(CommunityErrors::postNotFound);
  }

  private static ReportedPost view(ReportedPostRow r) {
    return new ReportedPost(
        r.publicId(),
        r.kind(),
        r.body(),
        r.status(),
        r.authorId(),
        r.reportCount(),
        r.latestReason(),
        r.createdAt());
  }
}
