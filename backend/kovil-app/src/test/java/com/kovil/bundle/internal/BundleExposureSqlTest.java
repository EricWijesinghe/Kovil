package com.kovil.bundle.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BundleExposureSqlTest {

  @Test
  void bundlesWithBlockedComponentsAreHidden() {
    assertThat(BundleRepository.liveByNeedSql())
        .contains("bc.bundle_id = bundle.id")
        .contains("NOT (NOT EXISTS")
        .contains("ts.kind = 'EXPOSURE_BLOCK'");
  }
}
