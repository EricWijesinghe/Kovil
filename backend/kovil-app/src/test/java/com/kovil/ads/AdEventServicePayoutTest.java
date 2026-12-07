package com.kovil.ads;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.ads.ServeRepository.ServeRow;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AdEventServicePayoutTest {

  private static ServeRow cpa(long bid, Long cap) {
    return new ServeRow(
        UUID.randomUUID(),
        UUID.randomUUID(),
        UUID.randomUUID(),
        AdPlacement.CAMPAIGN_LANDING,
        0L,
        Instant.EPOCH,
        AdPricingModel.CPA,
        bid,
        cap);
  }

  @Test
  void payoutIsCapWhenNoBidIsSet() {
    assertThat(AdEventService.payout(cpa(0L, 3000L))).isEqualTo(3000L);
  }

  @Test
  void payoutIsBidWhenBelowCap() {
    assertThat(AdEventService.payout(cpa(2000L, 3000L))).isEqualTo(2000L);
  }

  @Test
  void payoutIsCapWhenBidAboveCap() {
    assertThat(AdEventService.payout(cpa(5000L, 3000L))).isEqualTo(3000L);
  }
}
