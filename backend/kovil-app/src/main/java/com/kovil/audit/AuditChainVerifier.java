package com.kovil.audit;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Pure chain check: contiguous seq, prev_hash links to previous row_hash, stored hash matches
 * recomputed.
 */
public final class AuditChainVerifier {

  private AuditChainVerifier() {}

  /** Returns the seq of the first row that breaks the chain, or empty when the chain is intact. */
  public static Optional<Long> firstBrokenSeq(List<ChainLink> links) {
    String expectedPrev = null;
    long expectedSeq = links.isEmpty() ? 0 : links.getFirst().seq();
    for (ChainLink link : links) {
      boolean broken =
          link.seq() != expectedSeq
              || !Objects.equals(link.prevHash(), expectedPrev)
              || !link.recomputedHash().equals(link.rowHash());
      if (broken) {
        return Optional.of(link.seq());
      }
      expectedPrev = link.rowHash();
      expectedSeq++;
    }
    return Optional.empty();
  }
}
