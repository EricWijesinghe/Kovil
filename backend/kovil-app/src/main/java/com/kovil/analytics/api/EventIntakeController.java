package com.kovil.analytics.api;

import com.kovil.analytics.api.AnalyticsDtos.IntakeBatch;
import com.kovil.analytics.internal.AnalyticsService;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Anonymous client event intake. Rate limited per client address; batches capped in the service.
 */
@RestController
@RequestMapping("/v1/analytics")
public class EventIntakeController {

  private static final RateRule INTAKE_RULE =
      new RateRule("analytics.intake", 60, Duration.ofMinutes(1));

  private final AnalyticsService analytics;
  private final RateLimiter limiter;

  public EventIntakeController(AnalyticsService analytics, RateLimiter limiter) {
    this.analytics = analytics;
    this.limiter = limiter;
  }

  @PreAuthorize("permitAll()")
  @PostMapping("/events")
  public ResponseEntity<Void> intake(HttpServletRequest request, @RequestBody IntakeBatch batch) {
    limiter.consume("analytics.intake:" + request.getRemoteAddr(), INTAKE_RULE);
    analytics.intake(batch);
    return ResponseEntity.accepted().build();
  }
}
