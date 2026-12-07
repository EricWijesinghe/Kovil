package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class SellerApplicationStatusTest {

  @Test
  void requestedMovesOnlyToVerifying() {
    assertThat(SellerApplicationStatus.REQUESTED.canMoveTo(SellerApplicationStatus.VERIFYING))
        .isTrue();
    assertThat(SellerApplicationStatus.REQUESTED.canMoveTo(SellerApplicationStatus.APPROVED))
        .isFalse();
    assertThat(SellerApplicationStatus.REQUESTED.canMoveTo(SellerApplicationStatus.REJECTED))
        .isFalse();
  }

  @Test
  void verifyingDecidesApprovedOrRejected() {
    assertThat(SellerApplicationStatus.VERIFYING.moveTo(SellerApplicationStatus.APPROVED))
        .isEqualTo(SellerApplicationStatus.APPROVED);
    assertThat(SellerApplicationStatus.VERIFYING.canMoveTo(SellerApplicationStatus.REQUESTED))
        .isFalse();
  }

  @Test
  void terminalStatesRejectEverything() {
    assertThatThrownBy(
            () -> SellerApplicationStatus.APPROVED.moveTo(SellerApplicationStatus.REJECTED))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("APPROVED -> REJECTED");
    assertThat(SellerApplicationStatus.REJECTED.isOpen()).isFalse();
    assertThat(SellerApplicationStatus.VERIFYING.isOpen()).isTrue();
  }
}
