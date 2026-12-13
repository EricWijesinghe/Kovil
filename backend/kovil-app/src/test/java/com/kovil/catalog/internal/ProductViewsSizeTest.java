package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.CatalogDtos.SizeReference;
import com.kovil.catalog.api.CatalogDtos.Variant;
import com.kovil.catalog.internal.SizeConversion.SizeKind;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductViewsSizeTest {

  @Test
  void eachDistinctKnownTopSizeConvertsOnce() {
    List<SizeReference> out =
        ProductViews.sizeConversions(
            SizeKind.TOPS,
            List.of(variant("55", "BLACK"), variant("55", "WHITE"), variant("66", "BLACK")));

    assertThat(out)
        .containsExactly(
            new SizeReference("55", "4–6", "36", "8", "9"),
            new SizeReference("66", "8–10", "38–40", "10–12", "11–13"));
  }

  @Test
  void unknownSizesAreSkippedNotFailed() {
    assertThat(ProductViews.sizeConversions(SizeKind.TOPS, List.of(variant("XL", "BLACK"))))
        .isEmpty();
    assertThat(ProductViews.sizeConversions(SizeKind.TOPS, List.of())).isEmpty();
  }

  @Test
  void bottomsProductsConvertWaistSizes() {
    assertThat(ProductViews.sizeConversions(SizeKind.BOTTOMS, List.of(variant("27", "BLUE"))))
        .containsExactly(new SizeReference("27", "6", "38", "10", "11"));
  }

  private static Variant variant(String size, String color) {
    return new Variant(UUID.randomUUID(), size, color, null, 1);
  }
}
