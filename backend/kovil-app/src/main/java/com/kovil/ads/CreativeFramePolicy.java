package com.kovil.ads;

import java.net.URI;

/**
 * Origin check and CSP for creative HTML served from the sandboxed usercontent origin (ADR-035).
 */
public final class CreativeFramePolicy {

  private CreativeFramePolicy() {}

  /** True only when the request host equals the host of the configured usercontent origin. */
  public static boolean servedFrom(String requestHost, String usercontentOrigin) {
    if (requestHost == null || usercontentOrigin == null || usercontentOrigin.isBlank()) {
      return false;
    }
    try {
      String host = URI.create(usercontentOrigin.strip()).getHost();
      return host != null && host.equalsIgnoreCase(requestHost);
    } catch (IllegalArgumentException malformed) {
      return false;
    }
  }

  /**
   * No scripts, no connections, no fonts. Images from media only; the page may only be framed by
   * the web origin.
   */
  public static String csp(String webOrigin, String mediaOrigin) {
    String img = mediaOrigin == null || mediaOrigin.isBlank() ? "'none'" : mediaOrigin.strip();
    return "default-src 'none'; img-src "
        + img
        + "; style-src 'unsafe-inline'; frame-ancestors "
        + webOrigin.strip();
  }
}
