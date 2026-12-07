package com.kovil.trust.api;

import com.kovil.shared.security.Actor;
import com.kovil.trust.api.TrustDtos.ReportDecisionRequest;
import com.kovil.trust.api.TrustDtos.ReportView;
import com.kovil.trust.api.TrustDtos.TakedownStatus;
import com.kovil.trust.api.TrustDtos.TakedownView;
import com.kovil.trust.internal.TrustReportService;
import com.kovil.trust.internal.TrustTakedownService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Staff trust queue. Reads need trust:review:read; every decision needs trust:sanction:write. */
@RestController
@RequestMapping("/v1/admin/trust")
public class AdminTrustController {

  private static final String READ = "hasAuthority('" + TrustPermissions.REVIEW_READ + "')";
  private static final String WRITE = "hasAuthority('" + TrustPermissions.SANCTION_WRITE + "')";

  private final TrustReportService reports;
  private final TrustTakedownService takedowns;

  public AdminTrustController(TrustReportService reports, TrustTakedownService takedowns) {
    this.reports = reports;
    this.takedowns = takedowns;
  }

  @GetMapping("/reports")
  @PreAuthorize(READ)
  public List<ReportView> openReports(
      @RequestParam(name = "limit", required = false) Integer limit) {
    return reports.openQueue(limit);
  }

  @PostMapping("/reports/{id}/decision")
  @PreAuthorize(WRITE)
  public ReportView decideReport(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody ReportDecisionRequest body) {
    return reports.decide(Actor.from(authentication), id, body);
  }

  @GetMapping("/takedowns")
  @PreAuthorize(READ)
  public List<TakedownView> takedownQueue(
      @RequestParam(name = "status", required = false) TakedownStatus status,
      @RequestParam(name = "limit", required = false) Integer limit) {
    return takedowns.queue(status, limit);
  }

  @PostMapping("/takedowns/{id}/reject")
  @PreAuthorize(WRITE)
  public TakedownView reject(Authentication authentication, @PathVariable("id") UUID id) {
    return takedowns.reject(Actor.from(authentication), id);
  }

  @PostMapping("/takedowns/{id}/remove")
  @PreAuthorize(WRITE)
  public TakedownView remove(Authentication authentication, @PathVariable("id") UUID id) {
    return takedowns.remove(Actor.from(authentication), id);
  }

  @PostMapping("/takedowns/{id}/restore")
  @PreAuthorize(WRITE)
  public TakedownView restore(Authentication authentication, @PathVariable("id") UUID id) {
    return takedowns.restore(Actor.from(authentication), id);
  }
}
