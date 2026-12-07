package com.kovil.shipping.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierTrackingPort;
import java.time.Clock;
import org.junit.jupiter.api.Test;

class TrackingPollerIsolationTest {

  @Test
  void unexpectedFailureOnOneShipmentIsContained() {
    ShipmentRepository repo = mock(ShipmentRepository.class);
    ShipmentService service = mock(ShipmentService.class);
    CarrierTrackingPort carriers = mock(CarrierTrackingPort.class);
    ShipmentRow row = mock(ShipmentRow.class);
    when(carriers.track(any(), any())).thenThrow(new IllegalStateException("bad payload"));
    TrackingPoller poller = new TrackingPoller(repo, service, carriers, Clock.systemUTC());

    assertThatCode(() -> poller.pollIsolated(row)).doesNotThrowAnyException();
  }
}
