package com.kovil.ads.launch.api;

import com.kovil.ads.launch.LaunchAd;
import com.kovil.ads.launch.LaunchAdService;
import com.kovil.ads.launch.LaunchQuery;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public launch-ad serving and event intake. Both are rate limited per client address. */
@RestController
@RequestMapping("/v1/ads/launch")
class LaunchAdController {

  private static final Set<String> EVENTS = Set.of("IMPRESSION", "CLICK", "SKIP", "CLOSE");
  private static final RateRule SERVE_RULE =
      new RateRule("ads.launch.serve", 120, Duration.ofMinutes(1));
  private static final RateRule EVENT_RULE =
      new RateRule("ads.launch.event", 60, Duration.ofMinutes(1));

  private final LaunchAdService service;
  private final RateLimiter limiter;

  LaunchAdController(LaunchAdService service, RateLimiter limiter) {
    this.service = service;
    this.limiter = limiter;
  }

  @PreAuthorize("permitAll()")
  @GetMapping
  ResponseEntity<LaunchAdDtos.LaunchResponse> serve(
      HttpServletRequest request,
      @RequestParam String locale,
      @RequestParam String platform,
      @RequestParam(required = false) String appVersion,
      @RequestParam String deviceId,
      @RequestParam String installedAt) {
    limiter.consume("ads.launch.serve:" + request.getRemoteAddr(), SERVE_RULE);
    LaunchQuery query =
        new LaunchQuery(
            LaunchAdInputs.requireLocale(locale),
            LaunchAdInputs.requirePlatform(platform),
            LaunchAdInputs.requireVersion(appVersion),
            LaunchAdInputs.requireUuid(deviceId),
            LaunchAdInputs.parseInstant(installedAt));
    return service
        .serve(query, Instant.now())
        .map(d -> ResponseEntity.ok(LaunchAdDtos.LaunchResponse.from(d)))
        .orElseGet(() -> ResponseEntity.noContent().build());
  }

  @PreAuthorize("permitAll()")
  @PostMapping("/events")
  ResponseEntity<Void> event(
      HttpServletRequest request, @RequestBody LaunchAdDtos.EventRequest body) {
    limiter.consume("ads.launch.event:" + request.getRemoteAddr(), EVENT_RULE);
    if (body == null || body.adId() == null || body.deviceId() == null || body.kind() == null) {
      throw LaunchAdInputs.badRequest("adId, deviceId and kind are required");
    }
    if (!EVENTS.contains(body.kind())) {
      throw LaunchAdInputs.badRequest("unknown event kind");
    }
    String deviceId = LaunchAdInputs.requireUuid(body.deviceId());
    if (!service.recordEvent(body.adId(), deviceId, body.kind())) {
      throw new ProblemException(HttpStatus.NOT_FOUND, "NOT_FOUND", "launch ad not found");
    }
    return ResponseEntity.accepted().build();
  }

}
