package com.kovil.integration.carrier.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class MockCarrierTrackingAdapterTest {

  private static final Instant NOW = Instant.parse("2027-03-02T01:00:00Z");
  private final MockCarrierTrackingAdapter adapter =
      new MockCarrierTrackingAdapter(Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void deliveredSuffixReportsDelivered() {
    var snapshot = adapter.track(CarrierCode.CJ_LOGISTICS, "1234567890D");

    assertThat(snapshot.status()).isEqualTo(CarrierStatus.DELIVERED);
    assertThat(snapshot.lastEventAt()).isEqualTo(NOW);
  }

  @Test
  void otherWaybillsAreInTransit() {
    assertThat(adapter.track(CarrierCode.HANJIN, "1234567890").status())
        .isEqualTo(CarrierStatus.IN_TRANSIT);
  }

  @Test
  void waybillsStartingWithDoubleZeroAreUnknown() {
    assertThat(adapter.exists(CarrierCode.CJ_LOGISTICS, "00123456")).isFalse();
    assertThat(adapter.exists(CarrierCode.CJ_LOGISTICS, "1234567890")).isTrue();
  }
}
