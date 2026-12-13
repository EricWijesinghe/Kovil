package com.kovil.integration.carrier.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class MockCarrierTrackingAdapterTest {

  private static final Instant NOW = Instant.parse("2027-03-02T01:00:00Z");
  private final MockCarrierTrackingAdapter adapter =
      new MockCarrierTrackingAdapter(Clock.fixed(NOW, ZoneOffset.UTC), new MockEnvironment());

  @Test
  void deliveredSuffixReportsDelivered() {
    var snapshot = adapter.track(CarrierCode.CJ_LOGISTICS, "1234567890D");

    assertThat(snapshot.status()).isEqualTo(CarrierStatus.DELIVERED);
    assertThat(snapshot.lastEventAt()).isEqualTo(NOW);
  }

  @Test
  void refusesToStartUnderProd() {
    var prod = new MockEnvironment().withProperty("spring.profiles.active", "prod");

    assertThatThrownBy(() -> new MockCarrierTrackingAdapter(Clock.systemUTC(), prod))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void waybillsStartingWithDoubleZeroAreUnknownToTheCarrier() {
    assertThat(adapter.exists(CarrierCode.CJ_LOGISTICS, "00123456")).isFalse();
    assertThat(adapter.exists(CarrierCode.CJ_LOGISTICS, "1234567890")).isTrue();
    assertThat(adapter.exists(CarrierCode.CJ_LOGISTICS, "1234567890D")).isTrue();
  }

  @Test
  void otherWaybillsAreInTransit() {
    assertThat(adapter.track(CarrierCode.HANJIN, "1234567890").status())
        .isEqualTo(CarrierStatus.IN_TRANSIT);
  }
}
