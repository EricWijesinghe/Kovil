package com.kovil.community.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityAdminDtos.ReportedPost;
import com.kovil.community.api.CommunityAdminDtos.RestrictionKind;
import com.kovil.community.api.CommunityAdminDtos.RestrictionView;
import com.kovil.community.api.CommunityEvents;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff moderation: hide, restore and delete community posts, and restrict or suspend posting.
 * Every decision writes one audit row. Admin hides publish {@code ADMIN_HIDDEN}, which reclaims the
 * author's OOTD points without the 30-day window (spec 2.14).
 */
@Service
public class CommunityModerationService {

  static final String ADMIN_HIDDEN = "ADMIN_HIDDEN";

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
  public List<ReportedPost> reported(int limit) {
    return moderation.reported(limit);
  }

  @Transactional
  public void hide(Actor actor, UUID postId) {
    PostRef post = livePost(postId);
    posts.setStatus(post.id(), "HIDDEN");
    events.publishEvent(new CommunityEvents.PostRemoved(post.authorId(), postId, ADMIN_HIDDEN));
    record(actor, "community.post.hide", postId, "HIDDEN");
  }

  @Transactional
  public void restore(Actor actor, UUID postId) {
    PostRef post = livePost(postId);
    if (!"HIDDEN".equals(post.status())) {
      throw CommunityErrors.invalid("Only hidden posts can be restored");
    }
    posts.setStatus(post.id(), "VISIBLE");
    moderation.resetReports(post.id());
    record(actor, "community.post.restore", postId, "VISIBLE");
  }

  /** Keeps a reported post visible and clears its report count. */
  @Transactional
  public void keep(Actor actor, UUID postId) {
    PostRef post = livePost(postId);
    if (!"VISIBLE".equals(post.status())) {
      throw CommunityErrors.invalid("Only visible posts can be kept");
    }
    moderation.resetReports(post.id());
    record(actor, "community.post.keep", postId, "VISIBLE");
  }

  /** Deletes the post; the reason, when given, goes to the audit row with the status. */
  @Transactional
  public void delete(Actor actor, UUID postId, String reason) {
    PostRef post = livePost(postId);
    posts.setStatus(post.id(), "DELETED");
    events.publishEvent(new CommunityEvents.PostRemoved(post.authorId(), postId, "DELETED"));
    record(actor, "community.post.delete", postId, "DELETED", reason);
  }

  @Transactional
  public RestrictionView restrict(Actor actor, long userId, RestrictionKind kind, String reason) {
    Instant now = clock.instant();
    Instant endsAt =
        kind == RestrictionKind.POSTING_RESTRICTED
            ? ModerationPolicy.postingRestrictionEnd(now)
            : null;
    moderation.insertRestriction(
        Ids.newUuidV7(), userId, kind.name(), reason, actor.userId(), endsAt);
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            "community.member.restrict",
            "user",
            String.valueOf(userId),
            null,
            null,
            "{\"kind\":\"" + kind.name() + "\"}"));
    return new RestrictionView(kind.name(), endsAt);
  }

  @Transactional
  public void lift(Actor actor, long userId) {
    if (moderation.lift(userId) == 0) {
      throw CommunityErrors.notFound("No open sanction for this member");
    }
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            "community.member.lift",
            "user",
            String.valueOf(userId),
            null,
            null,
            null));
  }

  private PostRef livePost(UUID postId) {
    return posts
        .postRef(postId)
        .filter(p -> !"DELETED".equals(p.status()))
        .orElseThrow(CommunityErrors::postNotFound);
  }

  private void record(Actor actor, String action, UUID postId, String status) {
    record(actor, action, postId, status, null);
  }

  private void record(Actor actor, String action, UUID postId, String status, String reason) {
    String detail =
        reason == null
            ? "{\"status\":\"" + status + "\"}"
            : "{\"status\":\"" + status + "\",\"reason\":\"" + jsonEscape(reason) + "\"}";
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            "community_post",
            postId.toString(),
            null,
            null,
            detail));
  }

  /** Escapes a free-text reason for a JSON string: quotes, backslashes and control characters. */
  private static String jsonEscape(String text) {
    StringBuilder out = new StringBuilder(text.length());
    for (char c : text.toCharArray()) {
      if (c == '"' || c == '\\') {
        out.append('\\').append(c);
      } else if (c < 0x20) {
        out.append(String.format("\\u%04x", (int) c));
      } else {
        out.append(c);
      }
    }
    return out.toString();
  }
}
