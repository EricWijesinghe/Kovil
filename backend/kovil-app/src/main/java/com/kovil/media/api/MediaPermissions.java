package com.kovil.media.api;

/** Authority strings checked by @PreAuthorize; seeded in V62. */
public final class MediaPermissions {

  public static final String UPLOAD = "media:upload";
  public static final String READ = "media:read";

  private MediaPermissions() {}
}
