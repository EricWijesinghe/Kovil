package com.kovil.community.api;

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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
  }
}
