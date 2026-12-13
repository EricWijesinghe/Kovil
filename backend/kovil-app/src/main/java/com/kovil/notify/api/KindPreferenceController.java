package com.kovil.notify.api;

import com.kovil.notify.api.KindPreferenceDtos.KindPreference;
import com.kovil.notify.api.KindPreferenceDtos.KindPreferenceList;
import com.kovil.notify.api.KindPreferenceDtos.KindPreferenceUpdate;
import com.kovil.notify.internal.KindPreferenceService;
import com.kovil.shared.security.Principals;
import com.kovil.user.api.UserAccounts;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Per-kind inbox toggles. Every method acts on the caller's own account. */
@RestController
@RequestMapping("/v1/me/notification-kinds")
public class KindPreferenceController {

  private final UserAccounts accounts;
  private final KindPreferenceService kinds;

  public KindPreferenceController(UserAccounts accounts, KindPreferenceService kinds) {
    this.accounts = accounts;
    this.kinds = kinds;
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public KindPreferenceList list(@AuthenticationPrincipal Jwt jwt) {
    return kinds.list(accounts.require(Principals.publicId(jwt)).id());
  }

  @PutMapping("/{kind}")
  @PreAuthorize("isAuthenticated()")
  public KindPreference set(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable InboxKind kind,
      @Valid @RequestBody KindPreferenceUpdate body) {
    return kinds.set(accounts.require(Principals.publicId(jwt)).id(), kind, body.enabled());
  }
}
