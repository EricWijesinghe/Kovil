package com.kovil.community.api;

/**
 * Published when staff take a post off the feed; loyalty claws back its OOTD earn in the same
 * transaction.
 */
public final class CommunityEvents {

  private CommunityEvents() {}

  public record PostRemoved(long authorId, long postId) {}
}
