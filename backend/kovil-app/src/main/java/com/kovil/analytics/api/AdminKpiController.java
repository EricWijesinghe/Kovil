package com.kovil.analytics.api;

import com.kovil.analytics.api.AnalyticsDtos.AdminKpis;
import com.kovil.analytics.internal.AnalyticsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Staff dashboard counts (review queues, sellers, users, today's signups and paid value). */
@RestController
@RequestMapping("/v1/admin/kpis")
public class AdminKpiController {

  /** JWT authorities carry ROLE_* only, so staff reads gate on roles (same as sellers). */
  private static final String STAFF_PLUS = "hasAnyRole('DEVELOPER','ADMIN','STAFF')";

  private final AnalyticsService analytics;

  public AdminKpiController(AnalyticsService analytics) {
    this.analytics = analytics;
  }

  @GetMapping
  @PreAuthorize(STAFF_PLUS)
  public AdminKpis kpis() {
    return analytics.adminKpis();
  }
}
