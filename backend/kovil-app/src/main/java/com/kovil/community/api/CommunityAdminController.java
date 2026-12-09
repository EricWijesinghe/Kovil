package com.kovil.community.api;

import com.kovil.community.api.CommunityDtos.CreatedId;
import com.kovil.community.api.CommunityDtos.NewSeedPost;
import com.kovil.community.api.CommunityDtos.PinUpdate;
import com.kovil.community.api.CommunityDtos.PostView;
import com.kovil.community.internal.CommunityService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Operator seed posts and pinning (A-21). Writes are audited in the service. */
@RestController
@RequestMapping("/v1/admin/community/seed-posts")
public class CommunityAdminController {

  private static final String CONSOLE_ROLES = "hasAnyRole('STAFF','ADMIN','DEVELOPER')";

  private final CommunityService service;

  public CommunityAdminController(CommunityService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(CONSOLE_ROLES)
  public List<PostView> list() {
    return service.listSeedPosts();
  }

  @PostMapping
  @PreAuthorize(CONSOLE_ROLES)
  public ResponseEntity<CreatedId> create(
      Authentication authentication, @Valid @RequestBody NewSeedPost body) {
    UUID id = service.createSeedPost(Actor.from(authentication), body);
    return ResponseEntity.status(HttpStatus.CREATED).body(new CreatedId(id));
  }

  @PutMapping("/{id}/pin")
  @PreAuthorize(CONSOLE_ROLES)
  public ResponseEntity<Void> pin(
      Authentication authentication, @PathVariable UUID id, @Valid @RequestBody PinUpdate body) {
    service.setSeedPinned(Actor.from(authentication), id, body.pinned());
    return ResponseEntity.noContent().build();
  }
}
