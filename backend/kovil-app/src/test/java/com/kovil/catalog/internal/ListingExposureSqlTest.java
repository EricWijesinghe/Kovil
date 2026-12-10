package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.trust.api.ExposureBlock;
import org.junit.jupiter.api.Test;

class ListingExposureSqlTest {

  @Test
  void bestsellerRankingExcludesBlockedSellers() {
    assertThat(BestSellerRanking.RANK_SQL.formatted(ExposureBlock.sellerNotBlocked("p")))
        .contains("ts.kind = 'EXPOSURE_BLOCK'");
  }

  @Test
  void facetViewIsBypassedWhileAnyBlockIsActive() {
    assertThat(ProductFacets.viewUsable(true, false)).isTrue();
    assertThat(ProductFacets.viewUsable(true, true)).isFalse();
    assertThat(ProductFacets.viewUsable(false, false)).isFalse();
  }
}
