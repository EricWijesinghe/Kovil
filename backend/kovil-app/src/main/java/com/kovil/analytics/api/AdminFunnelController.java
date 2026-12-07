package com.kovil.analytics.api;

import static com.kovil.analytics.api.AnalyticsPermissions.FUNNEL_READ;

import com.kovil.analytics.api.AnalyticsDtos.FunnelReport;
import com.kovil.analytics.internal.AnalyticsService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only console funnel and ops KPIs. */
@RestController
@RequestMapping("/v1/admin/analytics")
public class AdminFunnelController {

  private static final String READ = "hasAuthority('" + FUNNEL_READ + "')";

  private final AnalyticsService analytics;

  public AdminFunnelController(AnalyticsService analytics) {
    this.analytics = analytics;
  }

  @GetMapping("/funnel")
  @PreAuthorize(READ)
  public FunnelReport funnel(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return analytics.funnel(from, to);
  }
}
