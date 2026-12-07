package com.kovil.recs.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Pure rule-based ranking. Candidates: co-purchase (weighted), then co-view; fill up to the limit
 * from same-category bestsellers. No ML.
 */
final class RelatedRanker {

  static final int LIMIT = 8;
  static final String CO_PURCHASE = "CO_PURCHASE";
  static final String CO_VIEW = "CO_VIEW";
  static final String CATEGORY_BESTSELLER = "CATEGORY_BESTSELLER";

  private static final long PURCHASE_WEIGHT = 3;

  private RelatedRanker() {}

  /** Co-occurrence count of {@code relatedId} with {@code productId}. */
  record Pair(long productId, long relatedId, long weight) {}

  /** A live product with its category and recent sold quantity. */
  record Product(long id, long categoryId, long soldQty) {}

  record Pick(long productId, long relatedId, String source, long score) {}

  /** Ranked picks per live product, best first, at most {@code limit} each. */
  static Map<Long, List<Pick>> rank(
      List<Pair> coView, List<Pair> coBuy, List<Product> live, int limit) {
    Map<Long, Product> byId =
        live.stream().collect(Collectors.toMap(Product::id, Function.identity()));
    Map<Long, Map<Long, Pick>> candidates = new HashMap<>();
    addPairs(candidates, coView, 1, CO_VIEW, byId);
    addPairs(candidates, coBuy, PURCHASE_WEIGHT, CO_PURCHASE, byId);
    Map<Long, List<Product>> bestByCategory = bestsellersByCategory(live);
    Map<Long, List<Pick>> out = new HashMap<>();
    for (Product p : live) {
      out.put(
          p.id(), picksFor(p, candidates.getOrDefault(p.id(), Map.of()), bestByCategory, limit));
    }
    return out;
  }

  private static void addPairs(
      Map<Long, Map<Long, Pick>> candidates,
      List<Pair> pairs,
      long weight,
      String source,
      Map<Long, Product> live) {
    for (Pair pair : pairs) {
      if (pair.productId() == pair.relatedId()
          || !live.containsKey(pair.productId())
          || !live.containsKey(pair.relatedId())) {
        continue;
      }
      Pick added = new Pick(pair.productId(), pair.relatedId(), source, weight * pair.weight());
      candidates
          .computeIfAbsent(pair.productId(), k -> new HashMap<>())
          .merge(pair.relatedId(), added, RelatedRanker::mergePicks);
    }
  }

  private static Pick mergePicks(Pick a, Pick b) {
    String source =
        CO_PURCHASE.equals(a.source()) || CO_PURCHASE.equals(b.source()) ? CO_PURCHASE : CO_VIEW;
    return new Pick(a.productId(), a.relatedId(), source, a.score() + b.score());
  }

  private static Map<Long, List<Product>> bestsellersByCategory(List<Product> live) {
    Comparator<Product> bestFirst =
        Comparator.comparingLong(Product::soldQty)
            .reversed()
            .thenComparing(Product::id, Comparator.reverseOrder());
    return live.stream()
        .sorted(bestFirst)
        .collect(Collectors.groupingBy(Product::categoryId, HashMap::new, Collectors.toList()));
  }

  private static List<Pick> picksFor(
      Product p, Map<Long, Pick> cands, Map<Long, List<Product>> bestByCategory, int limit) {
    List<Pick> picks =
        cands.values().stream()
            .sorted(Comparator.comparingLong(Pick::score).reversed().thenComparing(Pick::relatedId))
            .limit(limit)
            .collect(Collectors.toCollection(ArrayList::new));
    Set<Long> chosen = new HashSet<>();
    chosen.add(p.id());
    picks.forEach(pk -> chosen.add(pk.relatedId()));
    for (Product b : bestByCategory.getOrDefault(p.categoryId(), List.of())) {
      if (picks.size() >= limit) {
        break;
      }
      if (chosen.add(b.id())) {
        picks.add(new Pick(p.id(), b.id(), CATEGORY_BESTSELLER, b.soldQty()));
      }
    }
    return picks;
  }
}
