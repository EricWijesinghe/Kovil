package com.kovil.community.api;

import com.kovil.community.api.AdminCommunityDtos.ReasonRequest;
import com.kovil.community.api.AdminCommunityDtos.ReportedPost;
import com.kovil.community.api.AdminCommunityDtos.SanctionRequest;
import com.kovil.community.internal.CommunityModerationService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Community moderation for staff. Every route needs community:moderate. */
@RestController
@RequestMapping("/v1/admin/community")
public class AdminCommunityController {

  private static final String MODERATE = "hasAuthority('" + CommunityPermissions.MODERATE + "')";

  private final CommunityModerationService moderation;

  public AdminCommunityController(CommunityModerationService moderation) {
    this.moderation = moderation;
  }

  @GetMapping("/reports")
  @PreAuthorize(MODERATE)
  public CursorPage<ReportedPost> reports(
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return moderation.reportedPosts(cursor, limit);
  }

  @PostMapping("/posts/{postId}/hide")
  @PreAuthorize(MODERATE)
  public void hide(
      Authentication authentication,
      @PathVariable UUID postId,
      @Valid @RequestBody ReasonRequest body) {
    moderation.hide(Actor.from(authentication), postId, body.reason());
  }

  @PostMapping("/posts/{postId}/delete")
  @PreAuthorize(MODERATE)
  public void delete(
      Authentication authentication,
      @PathVariable UUID postId,
      @Valid @RequestBody ReasonRequest body) {
    moderation.delete(Actor.from(authentication), postId, body.reason());
  }

  @PostMapping("/posts/{postId}/restore")
  @PreAuthorize(MODERATE)
  public void restore(Authentication authentication, @PathVariable UUID postId) {
    moderation.restore(Actor.from(authentication), postId);
  }

  /** Keeps a reported post: clears its reports and shows it again if auto-hidden. */
  @PostMapping("/posts/{postId}/keep")
  @PreAuthorize(MODERATE)
  public void keep(Authentication authentication, @PathVariable UUID postId) {
    moderation.keep(Actor.from(authentication), postId);
  }

  @PostMapping("/members/{userId}/sanctions")
  @PreAuthorize(MODERATE)
  public void sanction(
      Authentication authentication,
      @PathVariable long userId,
      @Valid @RequestBody SanctionRequest body) {
    moderation.sanction(Actor.from(authentication), userId, body.kind(), body.reason());
  }

  @PostMapping("/members/{userId}/sanctions/lift")
  @PreAuthorize(MODERATE)
  public void lift(Authentication authentication, @PathVariable long userId) {
    moderation.lift(Actor.from(authentication), userId);
  }
}
