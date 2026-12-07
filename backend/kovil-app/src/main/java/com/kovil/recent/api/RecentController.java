package com.kovil.recent.api;

import static com.kovil.recent.api.RecentPermissions.RECENT_READ;
import static com.kovil.recent.api.RecentPermissions.RECENT_WRITE;

import com.kovil.recent.api.RecentDtos.RecentList;
import com.kovil.recent.api.RecentDtos.RecentMerge;
import com.kovil.recent.internal.RecentService;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Recently viewed products. Account routes act on the caller's own list only; the guest card lookup
 * is public (GET) and returns live products only.
 */
@RestController
@RequestMapping("/v1")
public class RecentController {

  private static final String READ = "hasAuthority('" + RECENT_READ + "')";
  private static final String WRITE = "hasAuthority('" + RECENT_WRITE + "')";

  private final RecentService service;

  public RecentController(RecentService service) {
    this.service = service;
  }

  @GetMapping("/me/recently-viewed")
  @PreAuthorize(READ)
  public RecentList list(
      Authentication authentication, @RequestParam(required = false) String lang) {
    return service.list(Actor.from(authentication).userId(), lang);
  }

  @PutMapping("/me/recently-viewed/{productId}")
  @PreAuthorize(WRITE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void record(Authentication authentication, @PathVariable UUID productId) {
    service.record(Actor.from(authentication).userId(), productId);
  }

  @PostMapping("/me/recently-viewed/merge")
  @PreAuthorize(WRITE)
  public RecentList merge(
      Authentication authentication,
      @RequestBody RecentMerge merge,
      @RequestParam(required = false) String lang) {
    return service.merge(Actor.from(authentication).userId(), merge, lang);
  }

  @DeleteMapping("/me/recently-viewed")
  @PreAuthorize(WRITE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clear(Authentication authentication) {
    service.clear(Actor.from(authentication).userId());
  }

  @GetMapping("/recently-viewed/products")
  @PreAuthorize("permitAll()")
  public RecentList guestCards(
      @RequestParam(required = false) String ids, @RequestParam(required = false) String lang) {
    return service.cardsFor(RecentIds.parse(ids), lang);
  }
}
