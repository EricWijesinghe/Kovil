package com.kovil.system.api;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Permissions;
import com.kovil.system.live.ConfigStreamHub;
import com.kovil.system.live.LiveAudience;
import com.kovil.system.live.LiveEvent;
import com.kovil.system.live.PublicConfigDoc;
import com.kovil.system.live.PublicConfigService;
import java.io.IOException;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Live config: the public document (ETag, 30 s) and the SSE change stream per audience. */
@RestController
@RequestMapping("/v1/config")
class PublicConfigController {

  private static final CacheControl PUBLIC_30S =
      CacheControl.maxAge(Duration.ofSeconds(30)).cachePublic();
  private static final Duration STREAM_TIMEOUT = Duration.ofMinutes(30);

  private final PublicConfigService config;
  private final ConfigStreamHub hub;

  PublicConfigController(PublicConfigService config, ConfigStreamHub hub) {
    this.config = config;
    this.hub = hub;
  }

  @GetMapping("/public")
  @PreAuthorize("permitAll()")
  ResponseEntity<PublicConfigDoc> publicConfig(
      @RequestParam(defaultValue = "customer") String audience,
      @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch,
      Authentication authentication) {
    LiveAudience target = LiveAudience.parse(audience);
    requireAuthIfNeeded(target, authentication);
    PublicConfigService.Snapshot snapshot = config.snapshot(target);
    if (snapshot.etag().equals(ifNoneMatch)) {
      return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
          .cacheControl(PUBLIC_30S)
          .eTag(snapshot.etag())
          .build();
    }
    return ResponseEntity.ok().cacheControl(PUBLIC_30S).eTag(snapshot.etag()).body(snapshot.doc());
  }

  /** SSE stream of {key, version}. Reconnects send Last-Event-ID to replay a missed version. */
  @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  @PreAuthorize("permitAll()")
  SseEmitter stream(
      @RequestParam(defaultValue = "customer") String audience,
      @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId,
      Authentication authentication) {
    LiveAudience target = LiveAudience.parse(audience);
    requireAuthIfNeeded(target, authentication);
    SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT.toMillis());
    Runnable unsubscribe =
        hub.subscribe(target, parseLastEventId(lastEventId), event -> send(emitter, event));
    emitter.onCompletion(unsubscribe::run);
    emitter.onError(error -> unsubscribe.run());
    return emitter;
  }

  private static void requireAuthIfNeeded(LiveAudience audience, Authentication authentication) {
    if (!audience.requiresAuth()) {
      return;
    }
    boolean canRead =
        authentication != null
            && authentication.getAuthorities().stream()
                .anyMatch(authority -> Permissions.SETTING_READ.equals(authority.getAuthority()));
    if (!canRead) {
      throw ProblemException.forbidden("setting:read required for this audience");
    }
  }

  private static long parseLastEventId(String raw) {
    if (raw == null || raw.isBlank()) {
      return ConfigStreamHub.NO_REPLAY;
    }
    try {
      return Long.parseLong(raw.trim());
    } catch (NumberFormatException malformed) {
      return ConfigStreamHub.NO_REPLAY;
    }
  }

  private static void send(SseEmitter emitter, LiveEvent event) {
    try {
      emitter.send(
          SseEmitter.event().id(String.valueOf(event.version())).name("config").data(event));
    } catch (IOException broken) {
      emitter.completeWithError(broken);
    }
  }
}
