package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RecsListingExposureSqlTest {

  private static final String PREDICATE = "ts.kind = 'EXPOSURE_BLOCK'";

  @Test
  void relatedStoredRailExcludesBlockedSellers() {
    assertThat(RecsRepository.STORED_RELATED_SQL).contains(PREDICATE);
  }

  @Test
  void categoryBestsellersRailExcludesBlockedSellers() {
    assertThat(RecsRepository.CATEGORY_BESTSELLERS_SQL).contains(PREDICATE);
  }
}
