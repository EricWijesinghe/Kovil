package com.kovil.auth.api;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.AuthProperties;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Staff refresh tokens travel only in an HttpOnly cookie (ADR-010 and the web token rule in
 * ADR-004). The JSON body carries the short-lived access token alone, so page scripts never hold a
 * refresh token. The cookie is scoped to the staff auth routes.
 */
@Component
public class StaffSessionCookies {

  public static final String NAME = "kovil_staff_rt";
  static final String PATH = "/v1/admin/auth";

  private final AuthProperties properties;

  public StaffSessionCookies(AuthProperties properties) {
    this.properties = properties;
  }

  /** Sets the refresh cookie and returns the session with its refresh token removed. */
  public AuthDtos.Session issue(AuthDtos.Session session, HttpServletResponse response) {
    response.addHeader(
        HttpHeaders.SET_COOKIE,
        cookie(session.refreshToken(), properties.staffRefreshTtl()).toString());
    return new AuthDtos.Session(session.accessToken(), null, session.me());
  }

  /** Expires the cookie on logout. */
  public void clear(HttpServletResponse response) {
    response.addHeader(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString());
  }

  static ResponseCookie cookie(String value, Duration maxAge) {
    return ResponseCookie.from(NAME, value)
        .httpOnly(true)
        .secure(true)
        .sameSite("Strict")
        .path(PATH)
        .maxAge(maxAge)
        .build();
  }
}
