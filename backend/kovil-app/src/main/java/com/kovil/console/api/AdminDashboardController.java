package com.kovil.console.api;

import com.kovil.console.AdminDashboard;
import com.kovil.console.AdminDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Console home KPIs and the 14-day trend. */
@RestController
@RequestMapping("/v1/admin/dashboard")
public class AdminDashboardController {

  private final AdminDashboardService dashboard;

  public AdminDashboardController(AdminDashboardService dashboard) {
    this.dashboard = dashboard;
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('DEVELOPER','ADMIN','STAFF')")
  public AdminDashboard view() {
    return dashboard.view();
  }
}
