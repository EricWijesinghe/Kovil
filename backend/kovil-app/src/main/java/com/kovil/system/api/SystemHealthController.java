package com.kovil.system.api;

import com.kovil.shared.security.Permissions;
import com.kovil.system.health.HealthChecks;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Console system health (spec 4.9). Probes live in HealthChecks; this maps them to the wire. */
@RestController
@RequestMapping("/v1/admin/system")
class SystemHealthController {

  private final HealthChecks checks;

  SystemHealthController(HealthChecks checks) {
    this.checks = checks;
  }

  @GetMapping("/health")
  @PreAuthorize("hasAuthority('" + Permissions.SETTING_READ + "')")
  List<CheckResult> health() {
    return checks.all().stream().map(r -> new CheckResult(r.id(), r.status(), r.detail())).toList();
  }

  record CheckResult(String id, String status, String detail) {}
}
