package com.kovil.bundle.api;

import com.kovil.bundle.api.BundleDtos.BundleDetail;
import com.kovil.bundle.api.BundleDtos.BundleDraft;
import com.kovil.bundle.api.BundleDtos.StatusChange;
import com.kovil.bundle.internal.BundleService;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Public bundle detail (LIVE only) and seller bundle commands (own rows only). */
@RestController
public class BundleController {

  private static final String WRITE = "hasAuthority('" + BundlePermissions.BUNDLE_WRITE + "')";

  private final BundleService service;

  public BundleController(BundleService service) {
    this.service = service;
  }

  @GetMapping("/v1/bundles/{id}")
  @PreAuthorize("permitAll()")
  public BundleDetail detail(@PathVariable UUID id) {
    return service.detail(id);
  }

  @PostMapping("/v1/seller/bundles")
  @PreAuthorize(WRITE)
  @ResponseStatus(HttpStatus.CREATED)
  public BundleDetail create(Authentication authentication, @RequestBody BundleDraft draft) {
    return service.create(Actor.from(authentication).userId(), draft);
  }

  @PutMapping("/v1/seller/bundles/{id}/status")
  @PreAuthorize(WRITE)
  public BundleDetail setStatus(
      Authentication authentication, @PathVariable UUID id, @RequestBody StatusChange change) {
    return service.setStatus(Actor.from(authentication).userId(), id, change);
  }
}
