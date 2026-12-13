package com.kovil.auth.api;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.ClientInfo;
import com.kovil.auth.internal.PasskeyService;
import com.kovil.auth.internal.StaffLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Passkey (WebAuthn) routes, gated by kovil.auth.passkey.enabled (off by default; 404 when off).
 * Public routes are listed in SecurityConfig.PUBLIC_ROUTES.
 */
@RestController
public class PasskeyController {

  private final PasskeyService passkeys;
  private final StaffLoginService staff;
  private final StaffSessionCookies cookies;

  public PasskeyController(
      PasskeyService passkeys, StaffLoginService staff, StaffSessionCookies cookies) {
    this.passkeys = passkeys;
    this.staff = staff;
    this.cookies = cookies;
  }

  @PostMapping("/v1/auth/passkeys/options")
  @PreAuthorize("isAuthenticated()")
  public AuthDtos.PasskeyRegistrationOptions registrationOptions(@AuthenticationPrincipal Jwt jwt) {
    return passkeys.registrationOptions(UUID.fromString(jwt.getSubject()));
  }

  @PostMapping("/v1/auth/passkeys")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<Void> register(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AuthDtos.PasskeyVerifyRequest body) {
    passkeys.register(UUID.fromString(jwt.getSubject()), body);
    return ResponseEntity.status(HttpStatus.CREATED).build();
  }

  @PostMapping("/v1/auth/passkeys/assertion/options")
  @PreAuthorize("permitAll()")
  public AuthDtos.LoginChallenge assertionOptions() {
    return passkeys.assertionOptions();
  }

  @PostMapping("/v1/auth/passkeys/assertion")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session assertCustomer(
      @Valid @RequestBody AuthDtos.PasskeyVerifyRequest body, HttpServletRequest request) {
    return passkeys.loginCustomer(body, ClientInfo.from(request));
  }

  @PostMapping("/v1/admin/auth/passkey")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session assertStaff(
      @Valid @RequestBody AuthDtos.PasskeyVerifyRequest body,
      HttpServletRequest request,
      HttpServletResponse response) {
    return cookies.issue(
        staff.completePasskey(body.challengeId(), body.credential(), ClientInfo.from(request)),
        request,
        response);
  }
}
