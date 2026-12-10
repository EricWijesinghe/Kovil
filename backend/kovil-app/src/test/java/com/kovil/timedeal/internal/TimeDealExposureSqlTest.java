package com.kovil.timedeal.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TimeDealExposureSqlTest {

  @Test
  void dealItemsExcludeBlockedSellers() {
    assertThat(TimeDealRepository.itemsSql()).contains("ts.kind = 'EXPOSURE_BLOCK'");
  }
}
