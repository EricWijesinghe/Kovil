package com.kovil.likes.api;

import com.kovil.likes.api.LikesDtos.LikeCount;
import com.kovil.likes.api.LikesDtos.LikeState;
import com.kovil.likes.api.LikesDtos.LikedProduct;
import com.kovil.likes.internal.LikeService;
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

/** Buyer wishlist: like and unlike a product, read like state, list liked products. */
@RestController
@RequestMapping("/v1/me/likes")
public class LikeController {

  private final LikeService service;

  public LikeController(LikeService service) {
    this.service = service;
  }

  @PutMapping("/{productId}")
  @PreAuthorize("hasAuthority('" + LikesPermissions.SOCIAL_WRITE + "')")
  public ResponseEntity<Void> like(Authentication authentication, @PathVariable UUID productId) {
    service.like(Actor.from(authentication).userId(), productId);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/{productId}")
  @PreAuthorize("hasAuthority('" + LikesPermissions.SOCIAL_WRITE + "')")
  public ResponseEntity<Void> unlike(Authentication authentication, @PathVariable UUID productId) {
    service.unlike(Actor.from(authentication).userId(), productId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{productId}")
  @PreAuthorize("isAuthenticated()")
  public LikeState state(Authentication authentication, @PathVariable UUID productId) {
    return service.state(Actor.from(authentication).userId(), productId);
  }

  @GetMapping("/count")
  @PreAuthorize("isAuthenticated()")
  public LikeCount count(Authentication authentication) {
    return service.count(Actor.from(authentication).userId());
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public CursorPage<LikedProduct> list(
      Authentication authentication,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.list(Actor.from(authentication).userId(), cursor, limit);
  }
}
