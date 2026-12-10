package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.CatalogDtos.SizeReference;
import com.kovil.catalog.api.CatalogDtos.Variant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductViewsSizeTest {

  @Test
  void eachDistinctKnownTopSizeConvertsOnce() {
    List<SizeReference> out =
        ProductViews.sizeConversions(
            List.of(variant("55", "BLACK"), variant("55", "WHITE"), variant("66", "BLACK")));

    assertThat(out)
        .containsExactly(
            new SizeReference("55", "4", "34", "6", "7"),
            new SizeReference("66", "8", "36", "10", "9"));
  }

  @Test
  void unknownSizesAreSkippedNotFailed() {
    assertThat(ProductViews.sizeConversions(List.of(variant("XL", "BLACK")))).isEmpty();
    assertThat(ProductViews.sizeConversions(List.of())).isEmpty();
  }

  private static Variant variant(String size, String color) {
    return new Variant(UUID.randomUUID(), size, color, null, 1);
  }
}
