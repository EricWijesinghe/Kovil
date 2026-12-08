package com.kovil.recs.api;

import com.kovil.recs.api.RecoSettingsDtos.Settings;
import com.kovil.recs.internal.RecoSettingsService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Recommendation settings. Reads need reco:admin:read; changes need reco:admin:write. */
@RestController
@RequestMapping("/v1/admin/reco/settings")
public class RecoAdminController {

  private static final String READ = "hasAuthority('" + RecoPermissions.READ + "')";
  private static final String WRITE = "hasAuthority('" + RecoPermissions.WRITE + "')";

  private final RecoSettingsService settings;

  public RecoAdminController(RecoSettingsService settings) {
    this.settings = settings;
  }

  @GetMapping
  @PreAuthorize(READ)
  public Settings current() {
    return settings.current();
  }

  @PutMapping
  @PreAuthorize(WRITE)
  public Settings update(Authentication authentication, @Valid @RequestBody Settings body) {
    return settings.update(Actor.from(authentication), body);
  }
}
