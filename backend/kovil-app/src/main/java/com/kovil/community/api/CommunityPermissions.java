package com.kovil.community.api;

import com.kovil.shared.security.Actor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;

/** Buyer community writes. Mirrors the {@code community:write} row seeded by V2056. */
public final class CommunityPermissions {

  public static final String WRITE = "community:write";

  /** Staff reads and writes for the community admin console; seeded by V7027. */
  public static final String ADMIN_READ = "community:admin:read";

  public static final String ADMIN_WRITE = "community:admin:write";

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
