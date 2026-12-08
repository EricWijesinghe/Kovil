package com.kovil.analytics.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.analytics.api.AnalyticsDtos.NationalityShare;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SignupShareTest {

  @Test
  void unknownAndBlankNationalitiesAreExcludedFromCountAndShare() {
    Map<String, Long> counts = new HashMap<>();
    counts.put("VN", 30L);
    counts.put("UZ", 10L);
    counts.put(null, 500L);
    counts.put("  ", 500L);

    List<NationalityShare> rows = SignupShare.compute(counts);

    assertThat(rows).extracting(NationalityShare::code).containsExactly("VN", "UZ");
    assertThat(SignupShare.totalDeclared(rows)).isEqualTo(40L);
    assertThat(rows.get(0).share()).isEqualTo(0.75);
  }

  @Test
  void shareExactlyAtTenPercentIsNotHighlighted() {
    Map<String, Long> counts = new HashMap<>();
    counts.put("NP", 10L);
    counts.put("PH", 90L);

    List<NationalityShare> rows = SignupShare.compute(counts);

    assertThat(rows)
        .filteredOn(r -> r.code().equals("NP"))
        .singleElement()
        .satisfies(r -> assertThat(r.highlighted()).isFalse());
  }

  @Test
  void shareAboveTenPercentIsHighlighted() {
    Map<String, Long> counts = new HashMap<>();
    counts.put("MN", 11L);
    counts.put("KZ", 89L);

    List<NationalityShare> rows = SignupShare.compute(counts);

    assertThat(rows)
        .filteredOn(r -> r.code().equals("MN"))
        .singleElement()
        .satisfies(r -> assertThat(r.highlighted()).isTrue());
    assertThat(rows)
        .filteredOn(r -> r.code().equals("KZ"))
        .singleElement()
        .satisfies(r -> assertThat(r.highlighted()).isTrue());
  }

  @Test
  void emptyInputGivesNoRowsAndZeroTotal() {
    List<NationalityShare> rows = SignupShare.compute(Map.of());

    assertThat(rows).isEmpty();
    assertThat(SignupShare.totalDeclared(rows)).isZero();
  }
}
