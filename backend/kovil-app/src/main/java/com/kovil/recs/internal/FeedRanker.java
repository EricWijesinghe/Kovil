package com.kovil.recs.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Home feed ranking: 0.4 preference + 0.2 season + 0.2 recency + 0.2 popularity, 1-in-5 exploration
 * slots, seller diversity caps. Pure: no I/O, never mutates its arguments.
 */
final class FeedRanker {

  static final double W_PREFERENCE = 0.4;
  static final double W_SEASON = 0.2;
  static final double W_RECENCY = 0.2;
  static final double W_POPULARITY = 0.2;

  /**
   * Default for the admin setting catalog.feed_explore_every: every fifth slot is an exploration
   * tile.
   */
  static final int DEFAULT_EXPLORE_EVERY = 5;

  static final int MAX_CONSECUTIVE_SELLER = 2;
  static final int SELLER_WINDOW = 20;
  static final int MAX_PER_SELLER_WINDOW = 4;
  static final double NEW_BOOST_DAYS = 7;
  static final double RECENCY_HORIZON_DAYS = 30;

  /** Popularity is capped at the 95th percentile so one bestseller cannot dominate. */
  static final double POPULARITY_PERCENTILE = 0.95;

  private FeedRanker() {}

  /**
   * One live product. {@code affinity} is the member's paid line count in its category (0 for
   * guests).
   */
  record Candidate(
      long id,
      UUID publicId,
      long sellerId,
      long categoryId,
      long soldQty,
      double ageDays,
      double affinity) {}

  record Pick(Candidate candidate, double score, boolean exploration) {}

  /**
   * Ranked feed, best first. Cold start (no affinity anywhere) reduces to popularity and recency.
   */
  static List<Pick> rank(List<Candidate> candidates) {
    return rank(candidates, DEFAULT_EXPLORE_EVERY);
  }

  /**
   * As {@link #rank(List)}, with every {@code exploreEvery}-th slot (1-based) an exploration tile.
   */
  static List<Pick> rank(List<Candidate> candidates, int exploreEvery) {
    double maxAffinity = candidates.stream().mapToDouble(Candidate::affinity).max().orElse(0);
    double popularityCap = popularityCap(candidates);
    List<Pick> scored = new ArrayList<>();
    for (Candidate c : candidates) {
      scored.add(new Pick(c, score(c, maxAffinity, popularityCap), false));
    }
    scored.sort(
        Comparator.comparingDouble(Pick::score)
            .reversed()
            .thenComparingLong(p -> p.candidate().id()));
    return interleave(scored, maxAffinity, exploreEvery);
  }

  static double score(Candidate c, double maxAffinity, double popularityCap) {
    double preference = maxAffinity > 0 ? c.affinity() / maxAffinity : 0;
    double season = 0; // shortcut: season score is 0 until categories carry a seasonal attribute.
    return W_PREFERENCE * preference
        + W_SEASON * season
        + W_RECENCY * recency(c.ageDays())
        + W_POPULARITY * popularity(c.soldQty(), popularityCap);
  }

  static double recency(double ageDays) {
    if (ageDays < NEW_BOOST_DAYS) return 1.0;
    return Math.max(0, 1 - ageDays / RECENCY_HORIZON_DAYS);
  }

  static double popularity(long soldQty, double cap) {
    if (cap <= 0) return 0;
    return Math.min(soldQty / cap, 1.0);
  }

  static double popularityCap(List<Candidate> candidates) {
    List<Long> sold = candidates.stream().map(Candidate::soldQty).sorted().toList();
    if (sold.isEmpty()) return 0;
    int index = (int) Math.ceil(POPULARITY_PERCENTILE * sold.size()) - 1;
    return Math.max(1, sold.get(Math.max(0, index)));
  }

  /**
   * Walks slots in order. Explore slots take the best candidate with no affinity (the exploration
   * pool); other slots take the best remaining ranked candidate. Seller caps skip a candidate, but
   * when every remaining candidate is capped the best one is taken so the feed never truncates.
   */
  private static List<Pick> interleave(List<Pick> scored, double maxAffinity, int exploreEvery) {
    List<Pick> ranked = new ArrayList<>(scored);
    List<Pick> explore = new ArrayList<>();
    for (Pick p : scored) {
      if (maxAffinity == 0 || p.candidate().affinity() == 0) explore.add(p);
    }
    List<Pick> out = new ArrayList<>();
    while (!ranked.isEmpty()) {
      boolean wantExplore = (out.size() + 1) % exploreEvery == 0 && !explore.isEmpty();
      Pick next = wantExplore ? nextAllowed(explore, out) : null;
      if (next != null) {
        explore.remove(next);
        ranked.remove(next);
        out.add(new Pick(next.candidate(), next.score(), true));
      } else {
        next = nextAllowed(ranked, out);
        ranked.remove(next);
        explore.remove(next);
        out.add(next);
      }
    }
    return out;
  }

  /** First pool entry that keeps the seller caps, else the first entry when none does. */
  private static Pick nextAllowed(List<Pick> pool, List<Pick> out) {
    for (Pick p : pool) {
      if (allowed(p.candidate().sellerId(), out)) return p;
    }
    return pool.isEmpty() ? null : pool.get(0);
  }

  static boolean allowed(long sellerId, List<Pick> out) {
    int run = 0;
    for (int i = out.size() - 1; i >= 0 && out.get(i).candidate().sellerId() == sellerId; i--) {
      run++;
    }
    if (run >= MAX_CONSECUTIVE_SELLER) return false;
    int from = Math.max(0, out.size() - (SELLER_WINDOW - 1));
    long inWindow =
        out.subList(from, out.size()).stream()
            .filter(p -> p.candidate().sellerId() == sellerId)
            .count();
    return inWindow < MAX_PER_SELLER_WINDOW;
  }
}
