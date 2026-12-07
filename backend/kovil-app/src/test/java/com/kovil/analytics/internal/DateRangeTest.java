package com.kovil.analytics.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DateRangeTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

  @Test
  void absentBoundsDefaultToThirtyDaysEndingToday() {
    DateRange range = DateRange.resolve(null, null, TODAY);

    assertThat(range.from()).isEqualTo(LocalDate.of(2026, 11, 8));
    assertThat(range.to()).isEqualTo(TODAY);
  }

  @Test
  void onlyOneBoundIsRejected() {
    assertThatThrownBy(() -> DateRange.resolve(TODAY, null, TODAY))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void invertedRangeIsRejected() {
    assertThatThrownBy(() -> DateRange.resolve(TODAY, TODAY.minusDays(1), TODAY))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void spanUpToLimitPassesAndOneDayMoreFails() {
    LocalDate start = TODAY.minusDays(DateRange.MAX_SPAN_DAYS - 1);

    assertThat(DateRange.resolve(start, TODAY, TODAY).from()).isEqualTo(start);
    assertThatThrownBy(() -> DateRange.resolve(start.minusDays(1), TODAY, TODAY))
        .isInstanceOf(ApiException.class);
  }
}
