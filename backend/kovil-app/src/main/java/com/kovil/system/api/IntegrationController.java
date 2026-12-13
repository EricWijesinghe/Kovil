package com.kovil.system.api;

import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.IntegrationService;
import com.kovil.system.IntegrationService.TestOutcome;
import com.kovil.system.IntegrationService.VendorStatus;
import com.kovil.system.IntegrationSetup;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/**
 * Integrations status, Test connection and setup-card first save (spec 2.18). DEVELOPER only.
 * Secret values are never returned. A first save fills an empty field at once (step-up, audited);
 * every replacement goes through /v1/admin/change-requests (step-up, 24 h cooldown).
 */
@RestController
@RequestMapping("/v1/admin/integrations")
class IntegrationController {

  private static final String READ = "hasAuthority('" + Permissions.SETTING_READ + "')";

  private final IntegrationService service;
  private final IntegrationSetup setup;

  IntegrationController(IntegrationService service, IntegrationSetup setup) {
    this.service = service;
    this.setup = setup;
  }

  /** Plaintext for a secret travels only in this body, over TLS, and is sealed before storage. */
  record SetupBody(JsonNode value) {}

  record VendorList(List<VendorStatus> vendors) {}

  @GetMapping
  @PreAuthorize(READ)
  VendorList list(Authentication authentication) {
    return new VendorList(service.list(Actor.from(authentication)));
  }

  @PostMapping("/{vendor}/test")
  @PreAuthorize(READ)
  TestOutcome test(Authentication authentication, @PathVariable String vendor) {
    return service.test(Actor.from(authentication), vendor);
  }

  @PutMapping("/{vendor}/fields/{field}")
  @PreAuthorize(READ)
  IntegrationSetup.Saved setup(
      Authentication authentication,
      @PathVariable String vendor,
      @PathVariable String field,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @RequestBody SetupBody body) {
    JsonNode value = body == null ? null : body.value();
    if (value == null) {
      throw new com.kovil.shared.error.ProblemException(
          org.springframework.http.HttpStatus.BAD_REQUEST,
          "VALIDATION_FAILED",
          "value is required");
    }
    return setup.save(Actor.from(authentication), vendor, field, value, stepUpToken);
  }
}
