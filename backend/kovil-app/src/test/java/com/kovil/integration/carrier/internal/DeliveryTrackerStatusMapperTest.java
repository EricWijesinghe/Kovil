package com.kovil.integration.carrier.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.integration.carrier.api.CarrierStatus;
import org.junit.jupiter.api.Test;

class DeliveryTrackerStatusMapperTest {

  @Test
  void mapsTerminalAndExceptionCodes() {
    assertThat(DeliveryTrackerStatusMapper.normalize("DELIVERED"))
        .isEqualTo(CarrierStatus.DELIVERED);
    assertThat(DeliveryTrackerStatusMapper.normalize("ATTEMPT_FAIL"))
        .isEqualTo(CarrierStatus.EXCEPTION);
  }

  @Test
  void unknownCodesNeverReportDelivered() {
    assertThat(DeliveryTrackerStatusMapper.normalize("SOMETHING_NEW"))
        .isEqualTo(CarrierStatus.IN_TRANSIT);
  }
}
