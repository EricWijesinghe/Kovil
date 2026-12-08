package com.kovil.system.api;

import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.system.IntegrationService;
import com.kovil.system.IntegrationService.TestOutcome;
import com.kovil.system.IntegrationService.VendorStatus;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Integrations status and Test connection (spec 2.18). Secret values are never returned; secret
 * writes go through /v1/admin/change-requests (DEVELOPER, step-up, cooldown).
 */
@RestController
@RequestMapping("/v1/admin/integrations")
class IntegrationController {

  private static final String READ = "hasAuthority('" + Permissions.SETTING_READ + "')";

  private final IntegrationService service;

  IntegrationController(IntegrationService service) {
    this.service = service;
  }

  record VendorList(List<VendorStatus> vendors) {}

  @GetMapping
  @PreAuthorize(READ)
  VendorList list() {
    return new VendorList(service.list());
  }

  @PostMapping("/{vendor}/test")
  @PreAuthorize(READ)
  TestOutcome test(Authentication authentication, @PathVariable String vendor) {
    return service.test(Actor.from(authentication), vendor);
  }
}
