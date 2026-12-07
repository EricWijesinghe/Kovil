package com.kovil.auth.api;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.ClientInfo;
import com.kovil.auth.internal.SessionService;
import com.kovil.auth.internal.StaffLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff sign-in: challenge, then TOTP. Public routes are listed in SecurityConfig.PUBLIC_ROUTES.
 */
@RestController
@RequestMapping("/v1/admin/auth")
public class StaffAuthController {

  private final StaffLoginService staff;
  private final SessionService sessions;

  public StaffAuthController(StaffLoginService staff, SessionService sessions) {
    this.staff = staff;
    this.sessions = sessions;
  }

  @PostMapping("/challenge")
  @PreAuthorize("permitAll()")
  public AuthDtos.LoginChallenge challenge(
      @Valid @RequestBody AuthDtos.StaffChallengeRequest body, HttpServletRequest request) {
    return staff.challenge(body.email(), body.turnstileToken(), ClientInfo.from(request));
  }

  @PostMapping("/totp")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session totp(
      @Valid @RequestBody AuthDtos.StaffTotpRequest body, HttpServletRequest request) {
    return staff.completeTotp(body.challengeId(), body.code(), ClientInfo.from(request));
  }

  @PostMapping("/logout")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt jwt) {
    sessions.logout(UUID.fromString(jwt.getClaimAsString("sid")));
    return ResponseEntity.noContent().build();
  }
}
