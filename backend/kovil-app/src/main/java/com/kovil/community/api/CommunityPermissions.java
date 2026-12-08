package com.kovil.community.api;

/** Buyer community writes. Mirrors the {@code community:write} row seeded by V93. */
public final class CommunityPermissions {

  public static final String WRITE = "community:write";

  /** Viewer id for guests: real user ids start at 1. */
  public static final long NO_VIEWER = 0L;

  private CommunityPermissions() {}
}
