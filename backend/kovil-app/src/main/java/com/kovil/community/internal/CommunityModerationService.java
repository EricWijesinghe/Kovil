package com.kovil.community.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.AdminCommunityDtos.ReportedPost;
import com.kovil.community.api.CommunityEvents;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff moderation of community posts. Hiding or deleting publishes PostRemoved, so loyalty claws
 * back the OOTD points the post earned.
 */
@Service
public class CommunityModerationService {

  static final int QUEUE_LIMIT = 100;
  static final String HIDDEN = "HIDDEN";
  static final String DELETED = "DELETED";
  static final String HIDE_AUDIT = "COMMUNITY_POST_HIDDEN";
  static final String DELETE_AUDIT = "COMMUNITY_POST_DELETED";

  private final CommunityModerationRepository repo;
  private final ApplicationEventPublisher events;
  private final AuditWriter audit;

  CommunityModerationService(
      CommunityModerationRepository repo, ApplicationEventPublisher events, AuditWriter audit) {
    this.repo = repo;
    this.events = events;
    this.audit = audit;
  }

  @Transactional(readOnly = true)
  public List<ReportedPost> reported() {
    return repo.reportedPosts(QUEUE_LIMIT);
  }

  @Transactional
  public void hide(Actor actor, UUID postId) {
    remove(actor, postId, HIDDEN, HIDE_AUDIT);
  }

  @Transactional
  public void delete(Actor actor, UUID postId) {
    remove(actor, postId, DELETED, DELETE_AUDIT);
  }

  /** Same status twice is a no-op. A deleted post cannot come back as hidden. */
  private void remove(Actor actor, UUID postId, String target, String action) {
    PostRef post =
        repo.lockPost(postId).orElseThrow(() -> ProblemException.notFound("post not found"));
    if (post.status().equals(target)) {
      return;
    }
    if (DELETED.equals(post.status())) {
      throw ProblemException.conflict("community.post_deleted", "post is already deleted");
    }
    repo.setStatus(post.id(), target);
    events.publishEvent(new CommunityEvents.PostRemoved(post.authorId(), postId, target));
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            "community_post",
            postId.toString(),
            null,
            null,
            null));
  }
}
