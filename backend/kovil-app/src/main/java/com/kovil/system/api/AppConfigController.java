package com.kovil.system.api;

import com.kovil.system.live.AppConfigDoc;
import com.kovil.system.live.AppConfigService;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public runtime app config (branding, links, legal, client flags). Anonymous, ETag-validated and
 * CDN-cacheable for 60 s with a 5 min stale window, so every client can read it at startup.
 */
@RestController
class AppConfigController {

  private static final CacheControl CACHE =
      CacheControl.maxAge(Duration.ofSeconds(60))
          .cachePublic()
          .staleWhileRevalidate(Duration.ofMinutes(5));

  private final AppConfigService config;

  AppConfigController(AppConfigService config) {
    this.config = config;
  }

  @GetMapping("/v1/public/app-config")
  @PreAuthorize("permitAll()")
  ResponseEntity<AppConfigDoc> appConfig(
      @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch) {
    AppConfigService.Snapshot snapshot = config.snapshot();
    if (snapshot.etag().equals(ifNoneMatch)) {
      return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
          .cacheControl(CACHE)
          .eTag(snapshot.etag())
          .build();
    }
    return ResponseEntity.ok().cacheControl(CACHE).eTag(snapshot.etag()).body(snapshot.doc());
  }
}
