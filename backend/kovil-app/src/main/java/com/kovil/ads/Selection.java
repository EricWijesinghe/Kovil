package com.kovil.ads;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pure ad selection: weighted pick for fixed slots, first-price with reserve for auctioned slots.
 */
public final class Selection {

  /** One eligible creative. {@code pctr} is the smoothed click-through prediction in (0, 1]. */
  public record Candidate(
      UUID campaignId, UUID creativeId, String variant, long bidKrw, double pctr, int weight) {}

  /**
   * Auction result: winner and the per-click price charged on click (first price (its own bid), at
   * least reserve).
   */
  public record Auction(Candidate winner, long clearingKrw) {}

  private Selection() {}

  /** Weighted random pick with an explicit seed so tests stay deterministic. */
  public static Optional<Candidate> pickFixed(List<Candidate> candidates, long seed) {
    long total = candidates.stream().mapToLong(Candidate::weight).sum();
    if (total <= 0) {
      return Optional.empty();
    }
    long point = Math.floorMod(seed, total);
    long cumulative = 0;
    for (Candidate c : candidates) {
      cumulative += c.weight();
      if (point < cumulative) {
        return Optional.of(c);
      }
    }
    return Optional.empty();
  }

  /**
   * First-price (ADR-036 rev.2): ranks by bid x pCTR, winner pays its own bid. Bids below the
   * reserve are excluded, so the clearing price is never below reserve. Ties break on creative id.
   */
  public static Optional<Auction> auction(List<Candidate> candidates, long reserveKrw) {
    return candidates.stream()
        .filter(c -> c.bidKrw() >= reserveKrw && c.bidKrw() > 0 && c.pctr() > 0)
        .sorted(
            Comparator.comparingDouble((Candidate c) -> score(c))
                .reversed()
                .thenComparing(c -> c.creativeId().toString()))
        .findFirst()
        .map(winner -> new Auction(winner, winner.bidKrw()));
  }

  private static double score(Candidate c) {
    return c.bidKrw() * c.pctr();
  }
}
