package com.kovil.community.api;

<<<<<<< HEAD
/** Community events other modules react to inside the publisher's transaction. */
=======
import java.util.UUID;

/** Outbound community events. Loyalty reclaims the points a removed post earned (C-66, A-13). */
>>>>>>> origin/main
public final class CommunityEvents {

  private CommunityEvents() {}

<<<<<<< HEAD
  /** A post left the feed: hidden by the report threshold or deleted by its author (A-13). */
  public record PostWithdrawn(long postId, long authorId) {}
=======
  /**
   * {@code cause} is DELETED (the author removed it) or HIDDEN (auto-hidden at the report
   * threshold).
   */
  public record PostRemoved(long authorId, UUID postId, String cause) {}
>>>>>>> origin/main
}
