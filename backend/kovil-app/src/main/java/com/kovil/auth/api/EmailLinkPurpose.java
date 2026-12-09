package com.kovil.auth.api;

import java.time.Duration;

/** What a single-use email link does, with its path on the app and its lifetime. */
public enum EmailLinkPurpose {
  VERIFY_EMAIL("/verify-email", Duration.ofHours(24)),
  RESET_PASSWORD("/reset-password", Duration.ofMinutes(30));

  private final String path;
  private final Duration ttl;

  EmailLinkPurpose(String path, Duration ttl) {
    this.path = path;
    this.ttl = ttl;
  }

  public String path() {
    return path;
  }

  public Duration ttl() {
    return ttl;
  }
}
