package com.kovil.telecom.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OrderStatusTest {

  @Test
  void handedOffOrderMovesToAnyReportableState() {
    assertThat(OrderStatus.HANDED_OFF.canMoveTo(OrderStatus.ACTIVATED)).isTrue();
    assertThat(OrderStatus.HANDED_OFF.canMoveTo(OrderStatus.FAILED)).isTrue();
    assertThat(OrderStatus.HANDED_OFF.canMoveTo(OrderStatus.CANCELLED)).isTrue();
    assertThat(OrderStatus.HANDED_OFF.canMoveTo(OrderStatus.PENDING)).isFalse();
  }

  @Test
  void onlyCancellationReversesAnActivation() {
    assertThat(OrderStatus.ACTIVATED.canMoveTo(OrderStatus.CANCELLED)).isTrue();
    assertThat(OrderStatus.ACTIVATED.canMoveTo(OrderStatus.FAILED)).isFalse();
    assertThat(OrderStatus.FAILED.canMoveTo(OrderStatus.ACTIVATED)).isFalse();
  }

  @Test
  void pendingIsNotReportableByPartners() {
    assertThat(OrderStatus.PENDING.isPartnerReportable()).isFalse();
    assertThat(OrderStatus.HANDED_OFF.isPartnerReportable()).isFalse();
  }
}
