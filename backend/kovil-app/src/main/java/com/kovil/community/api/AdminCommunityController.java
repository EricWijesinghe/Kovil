package com.kovil.community.api;

import com.kovil.community.api.AdminCommunityDtos.ReportedPost;
import com.kovil.community.internal.CommunityModerationService;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff review of reported community posts. Hide and delete reclaim the author's OOTD points. */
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
  public List<ReportedPost> reports() {
    return moderation.reported();
  }

  @PostMapping("/posts/{postId}/hide")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE)
  public void hide(Authentication authentication, @PathVariable UUID postId) {
    moderation.hide(Actor.from(authentication), postId);
  }

  @PostMapping("/posts/{postId}/delete")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE)
  public void delete(Authentication authentication, @PathVariable UUID postId) {
    moderation.delete(Actor.from(authentication), postId);
  }
}
