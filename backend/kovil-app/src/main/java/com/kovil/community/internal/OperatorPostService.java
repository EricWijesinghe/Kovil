package com.kovil.community.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityAdminDtos.OperatorPostRequest;
import com.kovil.community.api.CommunityAdminDtos.OperatorPostView;
import com.kovil.community.api.CommunityApi;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.media.api.MediaView;
import com.kovil.shared.security.Actor;
import com.kovil.user.api.UserAccounts;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seed posts written by the KOVIL operator account (A-21). Creation reuses the member post rules
 * (kind, product tags, rate limit). The account is seeded by migration V10296 and is not a login.
 */
@Service
public class OperatorPostService {

  /** Fixed by migration V10296__kovil_operator_account.sql. */
  static final UUID OPERATOR_PUBLIC_ID = UUID.fromString("c0ffee00-0000-4000-8000-000000000001");

  /**
   * shortcut: operator copy is always English (the auto-translation source), add a request field
   * when another source language is needed.
   */
  static final String OPERATOR_LANG = "en";

  private final CommunityApi community;
  private final CommunityRepository posts;
  private final OperatorPostRepository operator;
  private final UserAccounts accounts;
  private final AuditWriter audit;
  private final MediaApi media;

  OperatorPostService(
      CommunityApi community,
      CommunityRepository posts,
      OperatorPostRepository operator,
      UserAccounts accounts,
      AuditWriter audit,
      MediaApi media) {
    this.community = community;
    this.posts = posts;
    this.operator = operator;
    this.accounts = accounts;
    this.audit = audit;
    this.media = media;
  }

  @Transactional
  public UUID create(Actor actor, OperatorPostRequest request) {
    List<UUID> productIds = request.productIds() == null ? List.of() : request.productIds();
    String photoKey = photoKey(actor.userId(), request.photoMediaId());
    UUID postId =
        community.createPost(
            operatorUserId(),
            new NewPost(request.kind(), null, request.body(), photoKey, productIds, OPERATOR_LANG));
    PostRef post = posts.postRef(postId).orElseThrow(CommunityErrors::postNotFound);
    operator.markOperator(post.id(), request.pinned());
    record(actor, "community.operator_post.create", postId, request.pinned());
    return postId;
  }

  @Transactional
  public void setPinned(Actor actor, UUID postId, boolean pinned) {
    PostRef post = posts.postRef(postId).orElseThrow(CommunityErrors::postNotFound);
    if (operator.setPinned(post.id(), pinned) == 0) {
      throw CommunityErrors.notFound("Operator post not found");
    }
    String action = pinned ? "community.operator_post.pin" : "community.operator_post.unpin";
    record(actor, action, postId, pinned);
  }

  @Transactional(readOnly = true)
  public List<OperatorPostView> pinned(int limit) {
    return operator.pinned(limit);
  }

  /**
   * The staff member's own approved COMMUNITY upload becomes the post's public photo URL. Foreign,
   * unready or unapproved media is rejected by the media module.
   */
  private String photoKey(long uploaderId, UUID mediaId) {
    if (mediaId == null) {
      return null;
    }
    media.requireReadyOwned(uploaderId, MediaPurpose.COMMUNITY, List.of(mediaId));
    return media.publicViews(List.of(mediaId)).stream()
        .filter(view -> view.id().equals(mediaId))
        .findFirst()
        .map(MediaView::largeUrl)
        .orElseThrow(() -> CommunityErrors.notFound("Photo is not ready"));
  }

  private long operatorUserId() {
    return accounts.require(OPERATOR_PUBLIC_ID).id();
  }

  private void record(Actor actor, String action, UUID postId, boolean pinned) {
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            "community_post",
            postId.toString(),
            null,
            null,
            "{\"pinned\":" + pinned + "}"));
  }
}
