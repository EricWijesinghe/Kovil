package com.kovil.ads;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pure ad selection: weighted pick for fixed slots, generalized second price for auctioned slots.
 */
public final class Selection {

  /** One eligible creative. {@code pctr} is the smoothed click-through prediction in (0, 1]. */
  public record Candidate(
      UUID campaignId, UUID creativeId, String variant, long bidKrw, double pctr, int weight) {}

  /**
   * Auction result: winner and the per-click price charged on click (second price, capped at bid).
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
   * Ranks by bid x pCTR. Winner pays the smallest price that keeps its rank, floored at the reserve
   * and capped at its own bid. Ties break on creative id for determinism.
   */
  public static Optional<Auction> auction(List<Candidate> candidates, long reserveKrw) {
    List<Candidate> ranked =
        candidates.stream()
            .filter(c -> c.bidKrw() >= reserveKrw && c.bidKrw() > 0 && c.pctr() > 0)
            .sorted(
                Comparator.comparingDouble((Candidate c) -> score(c))
                    .reversed()
                    .thenComparing(c -> c.creativeId().toString()))
            .toList();
    if (ranked.isEmpty()) {
      return Optional.empty();
    }
    Candidate winner = ranked.get(0);
    if (ranked.size() == 1) {
      return Optional.of(new Auction(winner, Math.min(reserveKrw, winner.bidKrw())));
    }
    Candidate runnerUp = ranked.get(1);
    long needed = (long) Math.ceil(score(runnerUp) / winner.pctr());
    long clearing = Math.max(reserveKrw, Math.min(winner.bidKrw(), needed));
    return Optional.of(new Auction(winner, clearing));
  }

  private static double score(Candidate c) {
    return c.bidKrw() * c.pctr();
  }
}
