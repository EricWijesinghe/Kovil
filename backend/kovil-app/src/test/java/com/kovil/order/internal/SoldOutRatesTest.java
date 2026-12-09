package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class SoldOutRatesTest {

  @Test
  void percentHasOneDecimalHalfUp() {
    // 1 of 32 orders is 3.125%, shown as 3.1 on the sold-out notice.
    assertThat(SoldOutRates.of(1, 32).percent()).isEqualByComparingTo(new BigDecimal("3.1"));
    assertThat(SoldOutRates.of(1, 8).percent()).isEqualByComparingTo(new BigDecimal("12.5"));
  }

  @Test
  void noOrdersInWindowIsZeroPercent() {
    var rate = SoldOutRates.of(0, 0);

    assertThat(rate.percent()).isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(rate.warningPercent()).isEqualTo(5);
    assertThat(rate.windowDays()).isEqualTo(30);
  }

  @Test
  void reasonCodeMustBeKnown() {
    assertThat(SoldOutReason.parse("DEFECT_FOUND")).isEqualTo(SoldOutReason.DEFECT_FOUND);
    assertThatThrownBy(() -> SoldOutReason.parse("bogus")).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> SoldOutReason.parse(null)).isInstanceOf(ApiException.class);
  }
}
