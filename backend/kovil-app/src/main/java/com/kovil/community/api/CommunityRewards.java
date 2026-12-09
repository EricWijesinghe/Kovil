package com.kovil.community.api;

import java.util.UUID;

/**
 * Points for community activity, granted by loyalty. Community calls this port so the module does
 * not depend on loyalty, which already consumes community events.
 */
public interface CommunityRewards {

  /** Credits the OOTD reward for a post tagging a verified purchase. Returns points granted. */
  long ootdReward(long authorId, UUID postId);

  /** Credits a comment under the daily cap. Returns points granted, 0 when capped. */
  long commentReward(long authorId, long commentId);
}
