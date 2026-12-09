package com.kovil.community.api;

import com.kovil.shared.security.Actor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;

/** Buyer community writes. Mirrors the {@code community:write} row seeded by V2056. */
public final class CommunityPermissions {

  public static final String WRITE = "community:write";

  /**
   * Staff moderation of reported posts. Mirrors the {@code community:moderate} row seeded by
   * V10206.
   */
  public static final String MODERATE = "community:moderate";

  /** Viewer id for guests: real user ids start at 1. */
  public static final long NO_VIEWER = 0L;

  private CommunityPermissions() {}

  /** Guests have no principal to read; they get the NO_VIEWER sentinel. */
  public static long viewerOf(Authentication authentication) {
    if (authentication == null
        || authentication instanceof AnonymousAuthenticationToken
        || !authentication.isAuthenticated()) {
      return NO_VIEWER;
    }
    return Actor.from(authentication).userId();
  }
}
