package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.CatalogDtos.SizeConversionRow;
import com.kovil.catalog.internal.SizeConversion.SizeKind;
import java.util.List;
import java.util.Optional;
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
  void largerTopSizesContinueTheProgression() {
    // 77 and 88 must be larger than 66 (EU 38–40 / JP 11–13) in every system.
    assertThat(SizeConversion.tops())
        .contains(
            new SizeConversionRow("77", "12–14", "42–44", "14–16", "15–17"),
            new SizeConversionRow("88", "16–18", "46–48", "18–20", "19–21"));
  }

  @Test
  void everyTableHasRowsAndNoDuplicateKoreanSizes() {
    for (SizeKind kind : SizeKind.values()) {
      List<String> sizes = SizeConversion.rows(kind).stream().map(SizeConversionRow::kr).toList();
      assertThat(sizes).as(kind.name()).isNotEmpty().doesNotHaveDuplicates();
    }
  }

  @Test
  void bottomsUseWaistInches() {
    assertThat(SizeConversion.rows(SizeKind.BOTTOMS))
        .contains(new SizeConversionRow("26", "4", "36", "8", "9"));
  }

  @Test
  void shoesUseMillimetres() {
    assertThat(SizeConversion.rows(SizeKind.SHOES))
        .contains(new SizeConversionRow("235", "6.5", "37", "4", "23.5"));
  }

  @Test
  void underwearUsesBandSizes() {
    assertThat(SizeConversion.rows(SizeKind.UNDERWEAR))
        .contains(new SizeConversionRow("75", "34", "75", "34", "75"));
  }

  @Test
  void kindFollowsTheCategoryTree() {
    assertThat(SizeKind.fromSlugs(List.of("pants", "bottoms", "clothes")))
        .isEqualTo(SizeKind.BOTTOMS);
    assertThat(SizeKind.fromSlugs(List.of("skirts", "clothes"))).isEqualTo(SizeKind.BOTTOMS);
    assertThat(SizeKind.fromSlugs(List.of("shoes"))).isEqualTo(SizeKind.SHOES);
    assertThat(SizeKind.fromSlugs(List.of("underwear", "clothes"))).isEqualTo(SizeKind.UNDERWEAR);
    assertThat(SizeKind.fromSlugs(List.of("coats", "outer", "clothes"))).isEqualTo(SizeKind.TOPS);
    assertThat(SizeKind.fromSlugs(List.of())).isEqualTo(SizeKind.TOPS);
  }

  @Test
  void kindParsesThePathSegment() {
    assertThat(SizeKind.fromPath("bottoms")).isEqualTo(Optional.of(SizeKind.BOTTOMS));
    assertThat(SizeKind.fromPath("tops")).isEqualTo(Optional.of(SizeKind.TOPS));
    assertThat(SizeKind.fromPath("hats")).isEmpty();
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
    var refs = SizeConversion.forSizes(SizeKind.TOPS, List.of("77", "66", "77", "S", "999"));

    assertThat(refs).extracting(SizeConversion.Reference::kr).containsExactly("77", "66");
  }

  @Test
  void referencesUseTheProductsTable() {
    var refs = SizeConversion.forSizes(SizeKind.SHOES, List.of("240", "55"));

    assertThat(refs).extracting(SizeConversion.Reference::kr).containsExactly("240");
  }
}
