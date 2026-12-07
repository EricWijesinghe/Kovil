package com.kovil.system.api;

import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.system.FeatureFlag;
import com.kovil.system.FeatureFlagService;
import com.kovil.system.api.AdminFlagDtos.FlagResponse;
import com.kovil.system.api.AdminFlagDtos.FlagUpdate;
import java.time.Instant;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** DEVELOPER-only feature flag and kill switch administration (ADR-028). */
@RestController
@RequestMapping("/v1/admin/feature-flags")
class FeatureFlagController {

  private final FeatureFlagService service;

  FeatureFlagController(FeatureFlagService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + Permissions.FLAG_READ + "')")
  List<FlagResponse> list() {
    return service.list().stream().map(FlagResponse::of).toList();
  }

  @PostMapping("/{key}")
  @PreAuthorize("hasAuthority('" + Permissions.FLAG_WRITE + "')")
  FlagResponse update(
      Authentication authentication, @PathVariable String key, @RequestBody FlagUpdate body) {
    FlagValidation.requireKey(key);
    FlagValidation.validate(body);
    // updatedAt and updatedBy are set by the repository on write, so placeholders are fine here.
    FeatureFlag flag =
        new FeatureFlag(
            key,
            body.enabled(),
            body.rolloutPct(),
            List.copyOf(body.targetRoles()),
            List.copyOf(body.targetLocales()),
            body.killSwitch(),
            Instant.EPOCH,
            null);
    return FlagResponse.of(service.save(Actor.from(authentication), flag));
  }
}
