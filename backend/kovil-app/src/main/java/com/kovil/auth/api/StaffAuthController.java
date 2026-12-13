package com.kovil.auth.api;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.ClientInfo;
import com.kovil.auth.internal.SessionService;
import com.kovil.auth.internal.StaffLoginService;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff sign-in: challenge, then TOTP. Refresh rides in the HttpOnly cookie set by {@link
 * StaffSessionCookies} (browsers) or in the body for the native Manager app. Public routes are
 * listed in SecurityConfig.PUBLIC_ROUTES.
 */
@RestController
@RequestMapping("/v1/admin/auth")
public class StaffAuthController {

  private final StaffLoginService staff;
  private final SessionService sessions;
  private final StaffSessionCookies cookies;

  public StaffAuthController(
      StaffLoginService staff, SessionService sessions, StaffSessionCookies cookies) {
    this.staff = staff;
    this.sessions = sessions;
    this.cookies = cookies;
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
      @Valid @RequestBody AuthDtos.StaffTotpRequest body,
      HttpServletRequest request,
      HttpServletResponse response) {
    return cookies.issue(
        staff.completeTotp(body.challengeId(), body.code(), ClientInfo.from(request)),
        request,
        response);
  }

  /**
   * Rotates the refresh token and returns a new access token in the body. Browsers send the cookie;
   * the native app sends {@code {"refreshToken"}} with {@link StaffSessionCookies#CLIENT_HEADER}
   * and its cookie, if any, is ignored.
   */
  @PostMapping("/refresh")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session refresh(
      @CookieValue(name = StaffSessionCookies.NAME, required = false) String cookieToken,
      @Valid @RequestBody(required = false) AuthDtos.RefreshRequest body,
      HttpServletRequest request,
      HttpServletResponse response) {
    String refreshToken;
    if (StaffSessionCookies.nativeClient(request)) {
      refreshToken = body == null ? null : body.refreshToken();
    } else {
      refreshToken = cookieToken;
    }
    if (refreshToken == null || refreshToken.isBlank()) {
      throw new ApiException(
          HttpStatus.UNAUTHORIZED, ErrorCode.REFRESH_INVALID, "Invalid refresh token");
    }
    return cookies.issue(
        sessions.refreshStaff(refreshToken, ClientInfo.from(request)), request, response);
  }

  @PostMapping("/logout")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<Void> logout(
      @AuthenticationPrincipal Jwt jwt, HttpServletResponse response) {
    sessions.logout(UUID.fromString(jwt.getClaimAsString("sid")));
    cookies.clear(response);
    return ResponseEntity.noContent().build();
  }
}
