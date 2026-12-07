package com.kovil.auth.internal;

import com.kovil.user.api.UserAccounts;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Device and network facts recorded per attempt for risk scoring. Client-supplied values are
 * truncated.
 */
public record ClientInfo(String ip, String deviceId, String userAgent, String locale) {

  /** Request and response header carrying the device id; responses return the id to keep. */
  public static final String DEVICE_HEADER = "X-Device-Id";

  private static final int MAX_DEVICE_ID = 128;
  private static final int MAX_USER_AGENT = 512;

  public static ClientInfo from(HttpServletRequest request) {
    return new ClientInfo(
        request.getRemoteAddr(),
        truncate(request.getHeader(DEVICE_HEADER), MAX_DEVICE_ID),
        truncate(request.getHeader("User-Agent"), MAX_USER_AGENT),
        UserAccounts.localeFrom(request.getHeader("Accept-Language")));
  }

  private static String truncate(String value, int max) {
    if (value == null) {
      return null;
    }
    return value.length() <= max ? value : value.substring(0, max);
  }
}
