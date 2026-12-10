package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.settlement.api.FeeChangeScheduled;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FeeRateNoticeListenerTest {

  @Test
  void queuesTheRateNoticeForEverySellerWithDateAndRate() {
    NotifyApi notify = mock(NotifyApi.class);
    Instant effective = Instant.parse("2027-01-09T15:00:00Z");

    new FeeRateNoticeListener(notify)
        .on(new FeeChangeScheduled("SALES", 400, effective, List.of(7L, 9L)));

    Map<String, String> vars = Map.of("rate", "4%", "date", "2027-01-10");
    verify(notify)
        .enqueue(eq(7L), eq(NotifyCategory.SERVICE), eq(TemplateKey.FEE_RATE_NOTICE), eq(vars));
    verify(notify)
        .enqueue(eq(9L), eq(NotifyCategory.SERVICE), eq(TemplateKey.FEE_RATE_NOTICE), eq(vars));
    verifyNoMoreInteractions(notify);
  }

  @Test
  void formatsBasisPointsWithoutTrailingZeros() {
    assertThat(FeeRateNoticeListener.percentLabel(400)).isEqualTo("4%");
    assertThat(FeeRateNoticeListener.percentLabel(150)).isEqualTo("1.5%");
    assertThat(FeeRateNoticeListener.percentLabel(340)).isEqualTo("3.4%");
  }
}
