package com.kovil.notify.api;

import com.kovil.notify.api.NotifyDtos.Consent;
import com.kovil.notify.api.NotifyDtos.ConsentList;
import com.kovil.notify.api.NotifyDtos.MarketingConsentUpdate;
import com.kovil.notify.api.NotifyDtos.NotificationPreferences;
import com.kovil.notify.api.NotifyDtos.NotificationPreferencesPatch;
import com.kovil.notify.internal.PreferenceService;
import com.kovil.shared.security.Principals;
import com.kovil.user.api.UserAccounts;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Self-service channel preferences and consent. Every method acts on the caller's own account. */
@RestController
@RequestMapping("/v1/me")
public class NotifyController {

  private final UserAccounts accounts;
  private final PreferenceService preferences;

  public NotifyController(UserAccounts accounts, PreferenceService preferences) {
    this.accounts = accounts;
    this.preferences = preferences;
  }

  @GetMapping("/notification-preferences")
  @PreAuthorize("isAuthenticated()")
  public NotificationPreferences get(@AuthenticationPrincipal Jwt jwt) {
    return preferences.preferences(accounts.require(Principals.publicId(jwt)).id());
  }

  @PatchMapping("/notification-preferences")
  @PreAuthorize("isAuthenticated()")
  public NotificationPreferences update(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NotificationPreferencesPatch body) {
    return preferences.update(accounts.require(Principals.publicId(jwt)).id(), body);
  }

  @GetMapping("/consents")
  @PreAuthorize("isAuthenticated()")
  public ConsentList consents(@AuthenticationPrincipal Jwt jwt) {
    return preferences.consents(accounts.require(Principals.publicId(jwt)).id());
  }

  @PutMapping("/consents/marketing")
  @PreAuthorize("isAuthenticated()")
  public Consent marketing(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MarketingConsentUpdate body) {
    return preferences.setMarketing(accounts.require(Principals.publicId(jwt)).id(), body);
  }
}
