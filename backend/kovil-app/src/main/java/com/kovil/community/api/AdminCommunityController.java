package com.kovil.community.api;

<<<<<<< HEAD
import com.kovil.community.api.CommunityDtos.CreatedId;
import com.kovil.community.api.CommunityDtos.PinRequest;
import com.kovil.community.api.CommunityDtos.PostView;
import com.kovil.community.api.CommunityDtos.SeedPost;
import com.kovil.community.internal.CommunityService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
=======
import com.kovil.community.api.CommunityAdminDtos.ReportedPost;
import com.kovil.community.api.CommunityAdminDtos.RestrictionRequest;
import com.kovil.community.api.CommunityAdminDtos.RestrictionView;
import com.kovil.community.internal.CommunityModerationService;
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
>>>>>>> origin/main
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
<<<<<<< HEAD
import org.springframework.web.bind.annotation.RestController;

/** Operator (Kovil account) seed posts: create, list, pin and unpin. Staff roles only. */
@RestController
@RequestMapping("/v1/admin/community/seed-posts")
public class AdminCommunityController {

  private final CommunityService service;

  public AdminCommunityController(CommunityService service) {
    this.service = service;
  }

  @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
  @PostMapping
  public ResponseEntity<CreatedId> create(
      Authentication authentication, @Valid @RequestBody SeedPost request) {
    UUID id = service.createOperatorPost(Actor.from(authentication).userId(), request);
    return ResponseEntity.status(HttpStatus.CREATED).body(new CreatedId(id));
  }

  @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
  @GetMapping
  public CursorPage<PostView> list(
      Authentication authentication,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.listOperatorPosts(Actor.from(authentication).userId(), cursor, limit);
  }

  @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
  @PatchMapping("/{postId}/pin")
  public ResponseEntity<Void> pin(
      @PathVariable UUID postId, @Valid @RequestBody PinRequest request) {
    service.setOperatorPinned(postId, request.pinned());
    return ResponseEntity.noContent().build();
=======
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff community queue: reported posts, hide, restore, delete; admin member restrictions. */
@RestController
@RequestMapping("/v1/admin/community")
public class AdminCommunityController {

  private static final String MODERATE = "hasAuthority('" + CommunityPermissions.MODERATE + "')";
  private static final String SANCTION = "hasAuthority('" + CommunityPermissions.SANCTION + "')";

  private final CommunityModerationService moderation;
  private final UserAccounts accounts;

  public AdminCommunityController(CommunityModerationService moderation, UserAccounts accounts) {
    this.moderation = moderation;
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

  @PostMapping("/posts/{postId}/delete")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE)
  public void delete(Authentication authentication, @PathVariable UUID postId) {
    moderation.delete(Actor.from(authentication), postId);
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
>>>>>>> origin/main
  }
}
