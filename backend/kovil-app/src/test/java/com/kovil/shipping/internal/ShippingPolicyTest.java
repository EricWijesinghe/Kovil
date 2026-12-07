package com.kovil.shipping.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class ShippingPolicyTest {

  @Test
  void backoffDoublesFromOneMinute() {
    assertThat(ShippingPolicy.backoff(0)).isEqualTo(Duration.ofMinutes(1));
    assertThat(ShippingPolicy.backoff(1)).isEqualTo(Duration.ofMinutes(2));
    assertThat(ShippingPolicy.backoff(3)).isEqualTo(Duration.ofMinutes(8));
  }

  @Test
  void backoffIsCappedAtOneHour() {
    assertThat(ShippingPolicy.backoff(6)).isEqualTo(ShippingPolicy.MAX_BACKOFF);
    assertThat(ShippingPolicy.backoff(50)).isEqualTo(ShippingPolicy.MAX_BACKOFF);
  }

  @Test
  void negativeFailureCountFallsBackToBase() {
    assertThat(ShippingPolicy.backoff(-4)).isEqualTo(ShippingPolicy.BASE_BACKOFF);
  }
}
