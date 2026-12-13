package com.kovil.auth.api;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.AuthProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Staff refresh tokens travel only in an HttpOnly cookie (ADR-010 and the web token rule in
 * ADR-004). The JSON body carries the short-lived access token alone, so page scripts never hold a
 * refresh token. The cookie is scoped to the staff auth routes.
 *
 * <p>The native KOVIL Manager app has no page scripts and keeps its refresh token in the OS
 * keystore (excluded from backups), so it asks for body delivery with {@link #CLIENT_HEADER}. That
 * header is not in the CORS allowlist, and any request a browser makes is refused native mode:
 * browsers always attach {@code Origin} or {@code Sec-Fetch-*} to fetch/XHR POSTs and page scripts
 * cannot remove them (React Native's native HTTP stack sends neither). So a script on the console
 * origin cannot get a refresh token in a body, and a native refresh reads the body only.
 */
@Component
public class StaffSessionCookies {

  public static final String NAME = "kovil_staff_rt";
  static final String PATH = "/v1/admin/auth";
  public static final String CLIENT_HEADER = "X-Kovil-Client";
  public static final String NATIVE = "native";

  private final AuthProperties properties;

  public StaffSessionCookies(AuthProperties properties) {
    this.properties = properties;
  }

  /** True for the native Manager app, which takes the refresh token in the body. */
  public static boolean nativeClient(HttpServletRequest request) {
    return NATIVE.equals(request.getHeader(CLIENT_HEADER)) && !fromBrowser(request);
  }

  /** Headers only a browser adds (forbidden to page scripts). */
  static boolean fromBrowser(HttpServletRequest request) {
    if (request.getHeader(HttpHeaders.ORIGIN) != null) {
      return true;
    }
    var names = request.getHeaderNames();
    while (names != null && names.hasMoreElements()) {
      if (names.nextElement().toLowerCase(java.util.Locale.ROOT).startsWith("sec-fetch-")) {
        return true;
      }
    }
    return false;
  }

  /**
   * Browser: sets the refresh cookie and returns the session with its refresh token removed. Native
   * app: returns the session as is (refresh token in the body) and sets no cookie.
   */
  public AuthDtos.Session issue(
      AuthDtos.Session session, HttpServletRequest request, HttpServletResponse response) {
    if (nativeClient(request)) {
      return session;
    }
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
