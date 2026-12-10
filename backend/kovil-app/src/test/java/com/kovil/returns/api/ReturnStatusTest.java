package com.kovil.returns.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReturnStatusTest {

  @Test
  void happyPathWalksThroughPickupAndInspection() {
    assertThat(ReturnStatus.REQUESTED.canMoveTo(ReturnStatus.APPROVED)).isTrue();
    assertThat(ReturnStatus.APPROVED.canMoveTo(ReturnStatus.PICKUP_SCHEDULED)).isTrue();
    assertThat(ReturnStatus.PICKUP_SCHEDULED.canMoveTo(ReturnStatus.RECEIVED)).isTrue();
    assertThat(ReturnStatus.RECEIVED.canMoveTo(ReturnStatus.COMPLETED)).isTrue();
  }

  @Test
  void skippingStepsIsRejected() {
    assertThat(ReturnStatus.REQUESTED.canMoveTo(ReturnStatus.COMPLETED)).isFalse();
    assertThat(ReturnStatus.APPROVED.canMoveTo(ReturnStatus.RECEIVED)).isFalse();
    assertThat(ReturnStatus.REQUESTED.canMoveTo(ReturnStatus.RECEIVED)).isFalse();
  }

  @Test
  void sellerRejectIsOnlyAllowedBeforeApproval() {
    assertThat(ReturnStatus.REQUESTED.canMoveTo(ReturnStatus.REJECTED)).isTrue();
    assertThat(ReturnStatus.APPROVED.canMoveTo(ReturnStatus.REJECTED)).isFalse();
    assertThat(ReturnStatus.PICKUP_SCHEDULED.canMoveTo(ReturnStatus.REJECTED)).isFalse();
  }

  @Test
  void terminalStatesNeverMove() {
    for (ReturnStatus terminal :
        new ReturnStatus[] {
          ReturnStatus.REJECTED, ReturnStatus.COMPLETED, ReturnStatus.INSPECTION_FAILED
        }) {
      for (ReturnStatus next : ReturnStatus.values()) {
        assertThat(terminal.canMoveTo(next)).as(terminal + " -> " + next).isFalse();
      }
    }
  }

  @Test
  void openStatusesMatchTheDatabaseIndex() {
    assertThat(ReturnStatus.REQUESTED.isOpen()).isTrue();
    assertThat(ReturnStatus.RECEIVED.isOpen()).isTrue();
    assertThat(ReturnStatus.REJECTED.isOpen()).isFalse();
    assertThat(ReturnStatus.COMPLETED.isOpen()).isFalse();
  }

  @Test
  void exchangeWaitsForShipmentAfterPassedInspection() {
    assertThat(ReturnStatus.RECEIVED.canMoveTo(ReturnStatus.INSPECTION_PASSED)).isTrue();
    assertThat(ReturnStatus.INSPECTION_PASSED.canMoveTo(ReturnStatus.COMPLETED)).isTrue();
    assertThat(ReturnStatus.INSPECTION_PASSED.canMoveTo(ReturnStatus.INSPECTION_FAILED)).isFalse();
    assertThat(ReturnStatus.INSPECTION_PASSED.isOpen()).isTrue();
  }
}
