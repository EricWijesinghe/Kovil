package com.kovil.system.api;

import com.kovil.shared.security.Permissions;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Console system health (spec 4.9). Only the database is probed here. Every other check is reported
 * as UNMEASURED so the page never shows a green state it did not earn.
 */
@RestController
@RequestMapping("/v1/admin/system")
class SystemHealthController {

  static final String OK = "OK";
  static final String FAILED = "FAILED";
  static final String UNMEASURED = "UNMEASURED";

  private static final List<String> UNPROBED =
      List.of(
          "queue.depth",
          "outbox.lag",
          "webhook.lag",
          "delivery.rate",
          "ai.budget_burn",
          "app.version_distribution",
          "backup.last",
          "integration.status");

  private final JdbcClient jdbc;

  SystemHealthController(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/health")
  @PreAuthorize("hasAuthority('" + Permissions.SETTING_READ + "')")
  List<CheckResult> health() {
    List<CheckResult> out = new ArrayList<>();
    try {
      jdbc.sql("SELECT 1").query(Integer.class).single();
      out.add(new CheckResult("db", OK, null));
    } catch (RuntimeException e) {
      out.add(new CheckResult("db", FAILED, e.getClass().getSimpleName()));
    }
    for (String id : UNPROBED) {
      out.add(new CheckResult(id, UNMEASURED, "not probed yet"));
    }
    return out;
  }

  record CheckResult(String id, String status, String detail) {}
}
