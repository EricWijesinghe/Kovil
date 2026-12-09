package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.settlement.api.FeeRateChanged;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FeeRateChangeNotificationsTest {

  /** Fake provider: records every queued seller notice, never sends. */
  private static final class RecordingNotifyApi implements NotifyApi {
    final List<Long> recipients = new ArrayList<>();
    final List<Map<String, String>> variables = new ArrayList<>();

    @Override
    public boolean enqueue(
        long userId, NotifyCategory category, TemplateKey key, Map<String, String> vars) {
      assertThat(category).isEqualTo(NotifyCategory.SERVICE);
      assertThat(key).isEqualTo(TemplateKey.FEE_RATE_CHANGED);
      recipients.add(userId);
      variables.add(vars);
      return true;
    }
  }

  @Test
  void rateChangeNoticesEverySellerWithRateAndSeoulDate() {
    RecordingNotifyApi fake = new RecordingNotifyApi();
    // 2027-01-09T15:00Z is 2027-01-10 00:00 in Seoul.
    Instant effective = Instant.parse("2027-01-09T15:00:00Z");

    new FeeRateChangeNotifications(fake)
        .onFeeRateChanged(new FeeRateChanged("CATEGORY:7", 400, effective, List.of(11L, 12L)));

    assertThat(fake.recipients).containsExactly(11L, 12L);
    assertThat(fake.variables.get(0))
        .containsEntry("scope", "CATEGORY:7")
        .containsEntry("rate", "4")
        .containsEntry("effectiveDate", "2027-01-10");
  }

  @Test
  void fractionalRateKeepsItsDecimals() {
    RecordingNotifyApi fake = new RecordingNotifyApi();

    new FeeRateChangeNotifications(fake)
        .onFeeRateChanged(
            new FeeRateChanged(
                "OVERSEAS_CARD", 250, Instant.parse("2027-01-01T00:00:00Z"), List.of(5L)));

    assertThat(fake.variables.get(0)).containsEntry("rate", "2.5");
  }

  @Test
  void noSellersMeansNoNotice() {
    RecordingNotifyApi fake = new RecordingNotifyApi();

    new FeeRateChangeNotifications(fake)
        .onFeeRateChanged(new FeeRateChanged("DEFAULT", 300, Instant.now(), List.of()));

    assertThat(fake.recipients).isEmpty();
  }

  @Test
  void feeNoticeRendersInBothLanguages() {
    Map<String, String> vars =
        Map.of("scope", "DEFAULT", "rate", "3.5", "effectiveDate", "2027-01-10");

    assertThat(TemplateCatalog.render(TemplateKey.FEE_RATE_CHANGED, "en-US", vars).body())
        .contains("DEFAULT rate changes to 3.5% from 2027-01-10");
    assertThat(TemplateCatalog.render(TemplateKey.FEE_RATE_CHANGED, "ko-KR", vars).body())
        .contains("DEFAULT 요율이 3.5%로 바뀌어요");
  }
}
