package com.kovil.recs.api;

import com.kovil.recs.api.RecsDtos.FeedPage;
import com.kovil.recs.internal.FeedService;
import com.kovil.shared.security.Principals;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Home feed. Public: guests get popularity and recency; a signed-in member also gets preference.
 */
@RestController
@RequestMapping("/v1/feed")
class FeedController {

  private final FeedService service;

  FeedController(FeedService service) {
    this.service = service;
  }

  @GetMapping("/home")
  @PreAuthorize("permitAll()")
  FeedPage home(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit,
      @RequestParam(required = false) String lang) {
    UUID viewer = jwt == null ? null : Principals.publicId(jwt);
    return service.home(viewer, cursor, limit, lang);
  }
}
