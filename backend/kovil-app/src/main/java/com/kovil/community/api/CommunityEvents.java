package com.kovil.community.api;

/** Community events other modules react to inside the publisher's transaction. */
public final class CommunityEvents {

  private CommunityEvents() {}

  /** A post left the feed: hidden by the report threshold or deleted by its author (A-13). */
  public record PostWithdrawn(long postId, long authorId) {}
}
