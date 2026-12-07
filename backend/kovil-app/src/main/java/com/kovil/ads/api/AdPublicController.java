package com.kovil.ads.api;

import com.kovil.ads.AdEventService;
import com.kovil.ads.AdPlacement;
import com.kovil.ads.ServingService;
import com.kovil.ads.api.AdsDtos.EventRequest;
import com.kovil.ads.api.AdsDtos.ServeResponse;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Anonymous ad serving and event intake. Both are rate limited per client address. */
@RestController
@RequestMapping("/v1/ads")
class AdPublicController {

  private static final Pattern LOCALE = Pattern.compile("^[a-z]{2}(-[A-Za-z]{2,4})?$");
  private static final RateRule SERVE_RULE = new RateRule("ads.serve", 300, Duration.ofMinutes(1));
  private static final RateRule EVENT_RULE = new RateRule("ads.event", 120, Duration.ofMinutes(1));

  private final ServingService serving;
  private final AdEventService events;
  private final RateLimiter limiter;

  AdPublicController(ServingService serving, AdEventService events, RateLimiter limiter) {
    this.serving = serving;
    this.events = events;
    this.limiter = limiter;
  }

  @PreAuthorize("permitAll()")
  @GetMapping("/serve")
  ResponseEntity<ServeResponse> serve(
      HttpServletRequest request,
      @RequestParam String placement,
      @RequestParam String locale,
      @RequestParam String anonId) {
    limiter.consume("ads.serve:" + request.getRemoteAddr(), SERVE_RULE);
    AdPlacement slot = AdRequestParams.parsePlacement(placement);
    if (!LOCALE.matcher(locale).matches()) {
      throw AdRequestParams.badRequest("invalid locale");
    }
    return serving
        .serve(slot, locale, AdRequestParams.requireAnonId(anonId), Instant.now())
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.noContent().build());
  }

  @PreAuthorize("permitAll()")
  @PostMapping("/events")
  ResponseEntity<Void> event(HttpServletRequest request, @RequestBody EventRequest body) {
    limiter.consume("ads.event:" + request.getRemoteAddr(), EVENT_RULE);
    if (body == null || body.serveId() == null || body.kind() == null) {
      throw AdRequestParams.badRequest("serveId and kind are required");
    }
    events.record(body.serveId(), body.kind());
    return ResponseEntity.accepted().build();
  }
}
