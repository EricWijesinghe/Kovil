package com.kovil.community.api;

import java.util.UUID;

/** Outbound community events. Loyalty reclaims the points a removed post earned (C-66, A-13). */
public final class CommunityEvents {

  private CommunityEvents() {}

  /**
   * {@code cause} is DELETED (the author removed it) or HIDDEN (auto-hidden at the report
   * threshold).
   */
  public record PostRemoved(long authorId, UUID postId, String cause) {}
}
