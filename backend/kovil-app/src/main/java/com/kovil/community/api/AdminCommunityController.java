package com.kovil.community.api;

import com.kovil.community.api.CommunityAdminDtos.ModerationReasonRequest;
import com.kovil.community.api.CommunityAdminDtos.OperatorPostCreated;
import com.kovil.community.api.CommunityAdminDtos.OperatorPostRequest;
import com.kovil.community.api.CommunityAdminDtos.OperatorPostView;
import com.kovil.community.api.CommunityAdminDtos.ReportedPost;
import com.kovil.community.api.CommunityAdminDtos.RestrictionRequest;
import com.kovil.community.api.CommunityAdminDtos.RestrictionView;
import com.kovil.community.internal.CommunityModerationService;
import com.kovil.community.internal.OperatorPostService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.Limit;
import com.kovil.user.api.UserAccounts;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff community queue: reported posts, hide, restore, delete; admin member restrictions. */
@RestController
@RequestMapping("/v1/admin/community")
public class AdminCommunityController {

  private static final String MODERATE = "hasAuthority('" + CommunityPermissions.MODERATE + "')";
  private static final String SANCTION = "hasAuthority('" + CommunityPermissions.SANCTION + "')";

  private final CommunityModerationService moderation;
  private final OperatorPostService operatorPosts;
  private final UserAccounts accounts;

  public AdminCommunityController(
      CommunityModerationService moderation,
      OperatorPostService operatorPosts,
      UserAccounts accounts) {
    this.moderation = moderation;
    this.operatorPosts = operatorPosts;
    this.accounts = accounts;
  }

  @GetMapping("/reports")
  @PreAuthorize(MODERATE)
  public List<ReportedPost> reports(@RequestParam(name = "limit", required = false) Integer limit) {
    return moderation.reported(Limit.clamp(limit));
  }

  @PostMapping("/posts/{postId}/hide")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE)
  public void hide(Authentication authentication, @PathVariable UUID postId) {
    moderation.hide(Actor.from(authentication), postId);
  }

  @PostMapping("/posts/{postId}/restore")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE)
  public void restore(Authentication authentication, @PathVariable UUID postId) {
    moderation.restore(Actor.from(authentication), postId);
  }

  @PostMapping("/posts/{postId}/keep")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE)
  public void keep(Authentication authentication, @PathVariable UUID postId) {
    moderation.keep(Actor.from(authentication), postId);
  }

  /** Deletes the post and reclaims its points inside the window. The reason is optional. */
  @PostMapping("/posts/{postId}/delete")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE)
  public void delete(
      Authentication authentication,
      @PathVariable UUID postId,
      @Valid @RequestBody(required = false) ModerationReasonRequest body) {
    moderation.delete(Actor.from(authentication), postId, body == null ? null : body.reason());
  }

  /**
   * POSTING_RESTRICTED for 7 days, or SUSPENDED until lifted. The reason is kept in the audit
   * trail.
   */
  @PostMapping("/members/{memberId}/restrictions")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(SANCTION)
  public RestrictionView restrict(
      Authentication authentication,
      @PathVariable UUID memberId,
      @Valid @RequestBody RestrictionRequest body) {
    long userId = accounts.require(memberId).id();
    return moderation.restrict(Actor.from(authentication), userId, body.kind(), body.reason());
  }

  @PostMapping("/members/{memberId}/restrictions/lift")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(SANCTION)
  public void lift(Authentication authentication, @PathVariable UUID memberId) {
    long userId = accounts.require(memberId).id();
    moderation.lift(Actor.from(authentication), userId);
  }

  /** Kovil operator posts that are pinned, newest pin first (seed screen). */
  @GetMapping("/operator-posts/pinned")
  @PreAuthorize(MODERATE)
  public List<OperatorPostView> pinnedOperatorPosts(
      @RequestParam(name = "limit", required = false) Integer limit) {
    return operatorPosts.pinned(Limit.clamp(limit));
  }

  @PostMapping("/operator-posts")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(MODERATE)
  public OperatorPostCreated createOperatorPost(
      Authentication authentication, @Valid @RequestBody OperatorPostRequest body) {
    return new OperatorPostCreated(operatorPosts.create(Actor.from(authentication), body));
  }

  @PostMapping("/operator-posts/{postId}/pin")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE)
  public void pinOperatorPost(Authentication authentication, @PathVariable UUID postId) {
    operatorPosts.setPinned(Actor.from(authentication), postId, true);
  }

  @PostMapping("/operator-posts/{postId}/unpin")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE)
  public void unpinOperatorPost(Authentication authentication, @PathVariable UUID postId) {
    operatorPosts.setPinned(Actor.from(authentication), postId, false);
  }
}
