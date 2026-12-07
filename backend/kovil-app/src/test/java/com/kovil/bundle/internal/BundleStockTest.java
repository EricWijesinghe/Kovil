package com.kovil.bundle.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class BundleStockTest {

  @Test
  void unitsAreTheScarcestComponentInKits() {
    var parts =
        List.of(new BundleStock.Component(1, 10, true), new BundleStock.Component(2, 5, true));

    assertThat(BundleStock.units(parts)).isEqualTo(2);
  }

  @Test
  void aPausedComponentMakesTheKitUnsellable() {
    var parts =
        List.of(new BundleStock.Component(1, 10, true), new BundleStock.Component(1, 10, false));

    assertThat(BundleStock.units(parts)).isZero();
  }

  @Test
  void reservedStockNeverGoesNegative() {
    assertThat(BundleStock.units(List.of(new BundleStock.Component(1, -3, true)))).isZero();
  }

  @Test
  void emptyBundleHasNoStock() {
    assertThat(BundleStock.units(List.of())).isZero();
  }
}
