package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.CatalogDtos.SizeConversionRow;
import java.util.List;
import org.junit.jupiter.api.Test;

class SizeConversionTest {

  @Test
  void servesPrototypeRangesForTopSizes() {
    List<SizeConversionRow> tops = SizeConversion.tops();
    assertThat(tops)
        .contains(
            new SizeConversionRow("44", "0–2", "32–34", "4–6", "5–7"),
            new SizeConversionRow("55", "4–6", "36", "8", "9"),
            new SizeConversionRow("66", "8–10", "38–40", "10–12", "11–13"));
  }

  @Test
  void tableHasNoDuplicateKoreanSizes() {
    List<String> sizes = SizeConversion.tops().stream().map(SizeConversionRow::kr).toList();
    assertThat(sizes).doesNotHaveDuplicates();
  }

  @Test
  void convertsCentimetresToInchesRoundedToOneDecimal() {
    assertThat(SizeConversion.cmToInches(2.54)).isEqualTo(1.0);
    assertThat(SizeConversion.cmToInches(56)).isEqualTo(22.0);
    assertThat(SizeConversion.cmToInches(58)).isEqualTo(22.8);
    assertThat(SizeConversion.cmToInches(0)).isEqualTo(0.0);
  }

  @Test
  void referencesCoverKnownSizesOnceInFirstSeenOrder() {
    var refs = SizeConversion.forSizes(List.of("77", "66", "77", "S", "999"));

    assertThat(refs).extracting(SizeConversion.Reference::kr).containsExactly("77", "66");
  }
}
