package com.kovil.likes.api;

import com.kovil.likes.api.LikesDtos.FeedItem;
import com.kovil.likes.api.LikesDtos.FollowState;
import com.kovil.likes.api.LikesDtos.FollowedShop;
import com.kovil.likes.internal.FollowService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Buyer shop follows: follow, unfollow, followed shops, and new products from them. */
@RestController
@RequestMapping("/v1/me/follows")
public class FollowController {

  private final FollowService service;

  public FollowController(FollowService service) {
    this.service = service;
  }

  @PutMapping("/{shopId}")
  @PreAuthorize("hasAuthority('" + LikesPermissions.SOCIAL_WRITE + "')")
  public ResponseEntity<Void> follow(Authentication authentication, @PathVariable UUID shopId) {
    service.follow(Actor.from(authentication).userId(), shopId);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/{shopId}")
  @PreAuthorize("hasAuthority('" + LikesPermissions.SOCIAL_WRITE + "')")
  public ResponseEntity<Void> unfollow(Authentication authentication, @PathVariable UUID shopId) {
    service.unfollow(Actor.from(authentication).userId(), shopId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{shopId}")
  @PreAuthorize("isAuthenticated()")
  public FollowState state(Authentication authentication, @PathVariable UUID shopId) {
    return service.state(Actor.from(authentication).userId(), shopId);
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public CursorPage<FollowedShop> list(
      Authentication authentication,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.list(Actor.from(authentication).userId(), cursor, limit);
  }

  @GetMapping("/feed")
  @PreAuthorize("isAuthenticated()")
  public CursorPage<FeedItem> feed(
      Authentication authentication,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.feed(Actor.from(authentication).userId(), cursor, limit);
  }
}
