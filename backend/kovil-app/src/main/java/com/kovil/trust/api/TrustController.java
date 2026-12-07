package com.kovil.trust.api;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.security.Actor;
import com.kovil.trust.api.TrustDtos.AppealRequest;
import com.kovil.trust.api.TrustDtos.AppealView;
import com.kovil.trust.api.TrustDtos.CounterNoticeRequest;
import com.kovil.trust.api.TrustDtos.ReportRequest;
import com.kovil.trust.api.TrustDtos.ReportView;
import com.kovil.trust.api.TrustDtos.TakedownNotice;
import com.kovil.trust.api.TrustDtos.TakedownView;
import com.kovil.trust.internal.TrustReportService;
import com.kovil.trust.internal.TrustSanctionService;
import com.kovil.trust.internal.TrustTakedownService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Customer side: report, appeal, counter-notice, and the public takedown intake. */
@RestController
@RequestMapping("/v1/trust")
public class TrustController {

  private static final RateRule INTAKE_RULE =
      new RateRule("trust.takedown", 10, Duration.ofHours(1));

  private final TrustReportService reports;
  private final TrustTakedownService takedowns;
  private final TrustSanctionService sanctions;
  private final RateLimiter limiter;

  public TrustController(
      TrustReportService reports,
      TrustTakedownService takedowns,
      TrustSanctionService sanctions,
      RateLimiter limiter) {
    this.reports = reports;
    this.takedowns = takedowns;
    this.sanctions = sanctions;
    this.limiter = limiter;
  }

  @PostMapping("/reports")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + TrustPermissions.REPORT_WRITE + "')")
  public ReportView report(Authentication authentication, @Valid @RequestBody ReportRequest body) {
    return reports.submit(Actor.from(authentication), body);
  }

  /** Public: rights holders need no account. Rate limited per client address. */
  @PostMapping("/takedowns")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("permitAll()")
  public TakedownView notice(HttpServletRequest request, @Valid @RequestBody TakedownNotice body) {
    limiter.consume("trust.takedown:" + request.getRemoteAddr(), INTAKE_RULE);
    return takedowns.intake(body);
  }

  @PostMapping("/takedowns/{id}/counter-notice")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + TrustPermissions.COUNTER_WRITE + "')")
  public TakedownView counterNotice(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody CounterNoticeRequest body) {
    return takedowns.counterNotice(Actor.from(authentication), id, body);
  }

  @PostMapping("/sanctions/{id}/appeal")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + TrustPermissions.APPEAL_WRITE + "')")
  public AppealView appeal(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody AppealRequest body) {
    return sanctions.appeal(Actor.from(authentication), id, body.body());
  }
}
