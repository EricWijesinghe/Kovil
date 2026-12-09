package com.kovil.auth.api;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.StaffMfaService;
import com.kovil.shared.security.Principals;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Authenticator enrollment for the signed-in staff user (console Security screen). */
@RestController
@RequestMapping("/v1/admin/mfa/totp")
public class StaffMfaController {

  private final StaffMfaService mfa;

  public StaffMfaController(StaffMfaService mfa) {
    this.mfa = mfa;
  }

  @PostMapping("/setup")
  @PreAuthorize("isAuthenticated()")
  public AuthDtos.TotpSetup setup(@AuthenticationPrincipal Jwt jwt) {
    return mfa.start(Principals.publicId(jwt));
  }

  @PostMapping("/confirm")
  @PreAuthorize("isAuthenticated()")
  public AuthDtos.RecoveryCodes confirm(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AuthDtos.TotpConfirm body) {
    return mfa.confirm(Principals.publicId(jwt), body.code());
  }
}
