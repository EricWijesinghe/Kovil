package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.recs.api.RecoSettingsDtos.Settings;
import com.kovil.shared.web.ApiException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RecoSettingsServiceTest {

  private static Settings base() {
    return new Settings(
        new BigDecimal("0.400"),
        new BigDecimal("0.200"),
        new BigDecimal("0.200"),
        new BigDecimal("0.200"),
        new BigDecimal("0.200"),
        7,
        2,
        new BigDecimal("0.950"));
  }

  @Test
  void acceptsWeightsThatSumToOne() {
    Settings checked = RecoSettingsService.validate(base());
    assertThat(checked.wPreference()).isEqualByComparingTo("0.400");
  }

  @Test
  void rejectsWeightsThatDoNotSumToOne() {
    Settings off = withPreference("0.450");
    assertThatThrownBy(() -> RecoSettingsService.validate(off)).isInstanceOf(ApiException.class);
  }

  @Test
  void rejectsWeightsOutsideUnitRange() {
    Settings negative = withPreference("-0.100");
    assertThatThrownBy(() -> RecoSettingsService.validate(negative))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void enforcesDayAndRunLimits() {
    Settings tooLong =
        new Settings(
            base().wPreference(),
            base().wSeason(),
            base().wNewest(),
            base().wPopularity(),
            base().exploreRatio(),
            31,
            2,
            base().popularityCapPct());
    assertThatThrownBy(() -> RecoSettingsService.validate(tooLong))
        .isInstanceOf(ApiException.class);
    Settings tooLong2 =
        new Settings(
            base().wPreference(),
            base().wSeason(),
            base().wNewest(),
            base().wPopularity(),
            base().exploreRatio(),
            7,
            6,
            base().popularityCapPct());
    assertThatThrownBy(() -> RecoSettingsService.validate(tooLong2))
        .isInstanceOf(ApiException.class);
  }

  private static Settings withPreference(String w) {
    Settings b = base();
    return new Settings(
        new BigDecimal(w),
        b.wSeason(),
        b.wNewest(),
        b.wPopularity(),
        b.exploreRatio(),
        b.newProductDays(),
        b.sameSellerConsecutive(),
        b.popularityCapPct());
  }
}
