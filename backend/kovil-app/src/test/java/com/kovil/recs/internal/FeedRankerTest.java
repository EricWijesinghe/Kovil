package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.recs.internal.FeedRanker.Candidate;
import com.kovil.recs.internal.FeedRanker.Pick;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FeedRankerTest {

  private static Candidate item(long id, long seller, long sold, double ageDays, double affinity) {
    return new Candidate(id, UUID.randomUUID(), seller, 1L, sold, ageDays, affinity);
  }

  @Test
  void preferenceOutweighsPopularityWhenAffinityIsHigh() {
    Candidate loved = item(1, 10, 0, 90, 4);
    Candidate popular = item(2, 11, 100, 90, 0);

    List<Pick> ranked = FeedRanker.rank(List.of(popular, loved));

    assertThat(ranked.get(0).candidate().id()).isEqualTo(1L);
  }

  @Test
  void coldStartOrdersByPopularityAndNewBoost() {
    Candidate fresh = item(1, 10, 0, 1, 0);
    Candidate bestseller = item(2, 11, 50, 60, 0);
    Candidate stale = item(3, 12, 0, 60, 0);

    List<Pick> ranked = FeedRanker.rank(List.of(stale, bestseller, fresh));

    assertThat(ranked).extracting(p -> p.candidate().id()).containsExactly(1L, 2L, 3L);
    assertThat(ranked.stream().mapToDouble(Pick::score)).allMatch(Double::isFinite);
  }

  @Test
  void everyFifthSlotIsAnExplorationTileFromOutsideAffinity() {
    List<Candidate> pool = new java.util.ArrayList<>();
    for (long i = 1; i <= 10; i++) pool.add(item(i, i, 10, 1, i <= 5 ? 1 : 0));

    List<Pick> ranked = FeedRanker.rank(pool);

    assertThat(ranked.get(4).exploration()).isTrue();
    assertThat(ranked.get(4).candidate().affinity()).isZero();
    assertThat(ranked.get(9).exploration()).isTrue();
    assertThat(ranked.get(0).exploration()).isFalse();
  }

  @Test
  void configuredExploreEveryMovesExplorationTiles() {
    List<Candidate> pool = new java.util.ArrayList<>();
    for (long i = 1; i <= 9; i++) pool.add(item(i, i, 10, 1, i <= 4 ? 1 : 0));

    List<Pick> ranked = FeedRanker.rank(pool, new RecoWeights(0.4, 0.2, 0.2, 0.2, 3, 7));

    assertThat(ranked.get(2).exploration()).isTrue();
    assertThat(ranked.get(5).exploration()).isTrue();
    assertThat(ranked.get(4).exploration()).isFalse();
  }

  @Test
  void neverMoreThanTwoConsecutiveItemsFromOneSellerWhenAlternativesExist() {
    List<Candidate> pool = new java.util.ArrayList<>();
    for (long i = 1; i <= 6; i++) pool.add(item(i, 1, 50 - i, 1, 0));
    pool.add(item(100, 2, 1, 1, 0));
    pool.add(item(101, 3, 1, 1, 0));

    List<Pick> ranked = FeedRanker.rank(pool);

    for (int i = 2; i < ranked.size(); i++) {
      boolean run =
          ranked.get(i).candidate().sellerId() == ranked.get(i - 1).candidate().sellerId()
              && ranked.get(i - 1).candidate().sellerId()
                  == ranked.get(i - 2).candidate().sellerId();
      assertThat(run).isFalse();
    }
    assertThat(ranked).hasSize(pool.size());
  }

  @Test
  void popularityIsCappedAtNinetyFifthPercentile() {
    List<Candidate> pool = new java.util.ArrayList<>();
    for (long i = 1; i <= 20; i++) pool.add(item(i, i, i * 10, 60, 0));

    double cap = FeedRanker.popularityCap(pool);

    assertThat(cap).isEqualTo(190);
    assertThat(FeedRanker.popularity(10_000, cap)).isEqualTo(1.0);
    assertThat(FeedRanker.popularity(0, cap)).isZero();
  }

  @Test
  void recencyGivesNewProductsFullBoostThenDecays() {
    assertThat(FeedRanker.recency(0)).isEqualTo(1.0);
    assertThat(FeedRanker.recency(15)).isBetween(0.4, 0.6);
    assertThat(FeedRanker.recency(90)).isZero();
  }

  @Test
  void emptyPoolRanksToEmptyFeed() {
    assertThat(FeedRanker.rank(List.of())).isEmpty();
  }

  @Test
  void adminExploreRatioChangesEveryNthSlot() {
    List<Candidate> pool = new java.util.ArrayList<>();
    for (long i = 1; i <= 10; i++) pool.add(item(i, i, 10, 1, i <= 5 ? 1 : 0));
    RecoWeights everyThird = new RecoWeights(0.4, 0.2, 0.2, 0.2, 3, 7);

    List<Pick> ranked = FeedRanker.rank(pool, everyThird);

    assertThat(ranked.get(2).exploration()).isTrue();
    assertThat(ranked.get(5).exploration()).isTrue();
    assertThat(ranked.get(4).exploration()).isFalse();
  }

  @Test
  void newExposureWindowControlsWhenRecencyStartsDecaying() {
    assertThat(FeedRanker.recency(10, 14)).isEqualTo(1.0);
    assertThat(FeedRanker.recency(10, 7)).isLessThan(1.0);
  }

  @Test
  void zeroPreferenceWeightIgnoresAffinityInScore() {
    Candidate loved = item(1, 10, 0, 90, 4);
    Candidate popular = item(2, 11, 100, 90, 0);
    RecoWeights noPreference = new RecoWeights(0, 0.5, 0.0, 0.5, 5, 7);

    List<Pick> ranked = FeedRanker.rank(List.of(loved, popular), noPreference);

    assertThat(ranked.get(0).candidate().id()).isEqualTo(2);
  }
}
