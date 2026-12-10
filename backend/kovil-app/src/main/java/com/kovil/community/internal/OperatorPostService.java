package com.kovil.community.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityAdminDtos.OperatorPostRequest;
import com.kovil.community.api.CommunityAdminDtos.OperatorPostView;
import com.kovil.community.api.CommunityApi;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccounts;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seed posts written by the Kovil operator account (A-21). Creation reuses the member post rules
 * (kind, product tags, rate limit); the operator account id comes from configuration.
 */
@Service
public class OperatorPostService {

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
  private final UUID operatorPublicId;

  OperatorPostService(
      CommunityApi community,
      CommunityRepository posts,
      OperatorPostRepository operator,
      UserAccounts accounts,
      AuditWriter audit,
      @Value("${kovil.community.operator-account:}") String operatorAccount) {
    this.operatorPublicId = parseOperatorAccount(operatorAccount);
    this.community = community;
    this.posts = posts;
    this.operator = operator;
    this.accounts = accounts;
    this.audit = audit;
  }

  @Transactional
  public UUID create(Actor actor, OperatorPostRequest request) {
    List<UUID> productIds = request.productIds() == null ? List.of() : request.productIds();
    UUID postId =
        community.createPost(
            operatorUserId(),
            new NewPost(request.kind(), null, request.body(), null, productIds, OPERATOR_LANG));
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

  /** Blank means not configured; a malformed id fails at startup rather than on first write. */
  private static UUID parseOperatorAccount(String configured) {
    return configured == null || configured.isBlank() ? null : UUID.fromString(configured.strip());
  }

  private long operatorUserId() {
    if (operatorPublicId == null) {
      throw new ApiException(
          HttpStatus.SERVICE_UNAVAILABLE,
          ErrorCode.SERVICE_UNAVAILABLE,
          "Operator account is not configured");
    }
    return accounts.require(operatorPublicId).id();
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
