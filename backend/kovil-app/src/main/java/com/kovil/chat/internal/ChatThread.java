package com.kovil.chat.internal;

import java.util.UUID;

/** Thread row. Participants are fixed at open time; a thread never changes hands. */
record ChatThread(UUID id, long buyerId, long sellerId) {

  boolean includes(long userId) {
    return userId == buyerId || userId == sellerId;
  }

  /** The other party. Caller must check {@link #includes} first. */
  long counterpartOf(long userId) {
    return userId == buyerId ? sellerId : buyerId;
  }
}
