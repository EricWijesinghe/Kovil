package com.kovil.community.api;

import com.kovil.community.api.CommunityAdminDtos.PostStatus;
import com.kovil.community.api.CommunityAdminDtos.ReportedPost;
import com.kovil.community.api.CommunityAdminDtos.SanctionRequest;
import com.kovil.community.api.CommunityAdminDtos.SanctionView;
import com.kovil.community.api.CommunityAdminDtos.SeedPost;
import com.kovil.community.api.CommunityAdminDtos.SeedPostRequest;
import com.kovil.community.internal.AdminCommunityService;
import com.kovil.community.internal.AdminCommunityService.PostAction;
import com.kovil.shared.security.Actor;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff community console: reports, post moderation, sanctions and seed posts. */
@RestController
@RequestMapping("/v1/admin/community")
public class AdminCommunityController {

  private static final String READ = "hasAuthority('" + CommunityPermissions.ADMIN_READ + "')";
  private static final String WRITE = "hasAuthority('" + CommunityPermissions.ADMIN_WRITE + "')";

  private final AdminCommunityService admin;

  public AdminCommunityController(AdminCommunityService admin) {
    this.admin = admin;
  }

  @GetMapping("/reports")
  @PreAuthorize(READ)
  public List<ReportedPost> reports() {
    return admin.reported();
  }

  @PostMapping("/posts/{postId}/hide")
  @PreAuthorize(WRITE)
  public PostStatus hide(Authentication authentication, @PathVariable("postId") UUID postId) {
    return admin.moderate(Actor.from(authentication), postId, PostAction.HIDE);
  }

  @PostMapping("/posts/{postId}/restore")
  @PreAuthorize(WRITE)
  public PostStatus restore(Authentication authentication, @PathVariable("postId") UUID postId) {
    return admin.moderate(Actor.from(authentication), postId, PostAction.RESTORE);
  }

  @PostMapping("/posts/{postId}/delete")
  @PreAuthorize(WRITE)
  public PostStatus delete(Authentication authentication, @PathVariable("postId") UUID postId) {
    return admin.moderate(Actor.from(authentication), postId, PostAction.DELETE);
  }

  @GetMapping("/users/{userId}/sanctions")
  @PreAuthorize(READ)
  public List<SanctionView> sanctions(@PathVariable("userId") long userId) {
    return admin.sanctions(userId);
  }

  @PostMapping("/users/{userId}/sanctions")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(WRITE)
  public SanctionView restrict(
      Authentication authentication,
      @PathVariable("userId") long userId,
      @Valid @RequestBody SanctionRequest body) {
    return admin.restrict(Actor.from(authentication), userId, body);
  }

  @PostMapping("/sanctions/{sanctionId}/lift")
  @PreAuthorize(WRITE)
  public void lift(Authentication authentication, @PathVariable("sanctionId") UUID sanctionId) {
    admin.lift(Actor.from(authentication), sanctionId);
  }

  @GetMapping("/seed-posts")
  @PreAuthorize(READ)
  public List<SeedPost> seeds() {
    return admin.seeds();
  }

  @PostMapping("/seed-posts")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(WRITE)
  public UUID createSeed(Authentication authentication, @Valid @RequestBody SeedPostRequest body) {
    return admin.createSeed(Actor.from(authentication), body);
  }

  @PostMapping("/seed-posts/{postId}/pin")
  @PreAuthorize(WRITE)
  public void pin(Authentication authentication, @PathVariable("postId") UUID postId) {
    admin.setPinned(Actor.from(authentication), postId, true);
  }

  @PostMapping("/seed-posts/{postId}/unpin")
  @PreAuthorize(WRITE)
  public void unpin(Authentication authentication, @PathVariable("postId") UUID postId) {
    admin.setPinned(Actor.from(authentication), postId, false);
  }
}
