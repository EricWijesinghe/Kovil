package com.kovil.community.api;

import com.kovil.community.api.CommunityDtos.ModerationRequest;
import com.kovil.community.api.CommunityDtos.ReportedPost;
import com.kovil.community.internal.CommunityService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import jakarta.validation.Valid;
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

/** Staff community moderation: the report queue and hide or delete of a reported post. */
@RestController
@RequestMapping("/v1/admin/community")
public class AdminCommunityController {

  private static final String MODERATE = "hasAuthority('" + CommunityPermissions.MODERATE + "')";

  private final CommunityService community;

  public AdminCommunityController(CommunityService community) {
    this.community = community;
  }

  @GetMapping("/reports")
  @PreAuthorize(MODERATE)
  public CursorPage<ReportedPost> reports(
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return community.reportedPosts(cursor, limit);
  }

  /** Hides or deletes the post; points reclaim through the same event a self-delete uses. */
  @PostMapping("/posts/{postId}/moderation")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE)
  public void moderate(
      Authentication authentication,
      @PathVariable UUID postId,
      @Valid @RequestBody ModerationRequest body) {
    community.moderate(Actor.from(authentication), postId, body.action());
  }
}
