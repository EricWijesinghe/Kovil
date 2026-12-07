package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.recs.internal.RelatedRanker.Pair;
import com.kovil.recs.internal.RelatedRanker.Pick;
import com.kovil.recs.internal.RelatedRanker.Product;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RelatedRankerTest {

  private static final List<Product> LIVE =
      List.of(
          new Product(1, 10, 0),
          new Product(2, 10, 0),
          new Product(3, 10, 0),
          new Product(4, 10, 50),
          new Product(5, 20, 99));

  @Test
  void coPurchaseOutranksCoViewAndSourceIsPurchase() {
    List<Pick> picks =
        RelatedRanker.rank(List.of(new Pair(1, 2, 1)), List.of(new Pair(1, 3, 1)), LIVE, 8).get(1L);

    assertThat(picks.get(0)).isEqualTo(new Pick(1, 3, RelatedRanker.CO_PURCHASE, 3));
    assertThat(picks.get(1)).isEqualTo(new Pick(1, 2, RelatedRanker.CO_VIEW, 1));
  }

  @Test
  void excludesSelfAndNonLiveProducts() {
    List<Pick> picks =
        RelatedRanker.rank(
                List.of(new Pair(1, 1, 9), new Pair(1, 42, 9), new Pair(1, 2, 1)),
                List.of(),
                LIVE,
                8)
            .get(1L);

    assertThat(picks).extracting(Pick::relatedId).containsExactly(2L, 4L, 3L);
  }

  @Test
  void fillsFromSameCategoryBestsellersWithoutCrossingCategories() {
    List<Pick> picks = RelatedRanker.rank(List.of(), List.of(), LIVE, 8).get(1L);

    assertThat(picks).extracting(Pick::relatedId).containsExactly(4L, 3L, 2L);
    assertThat(picks).allMatch(p -> p.source().equals(RelatedRanker.CATEGORY_BESTSELLER));
  }

  @Test
  void capsAtLimitAndKeepsBestFirst() {
    Map<Long, List<Pick>> out =
        RelatedRanker.rank(List.of(new Pair(1, 2, 1), new Pair(1, 3, 2)), List.of(), LIVE, 2);

    assertThat(out.get(1L)).extracting(Pick::relatedId).containsExactly(3L, 2L);
  }

  @Test
  void emptyInputYieldsEmptyPicksPerProduct() {
    Map<Long, List<Pick>> out = RelatedRanker.rank(List.of(), List.of(), List.of(), 8);

    assertThat(out).isEmpty();
  }
}
