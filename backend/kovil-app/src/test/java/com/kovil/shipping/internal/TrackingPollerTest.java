package com.kovil.shipping.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TrackingPollerTest {

  private static final Instant NOW = Instant.parse("2027-03-02T01:00:00Z");
  private final ShipmentRepository repo = mock(ShipmentRepository.class);
  private final ShipmentService service = mock(ShipmentService.class);
  private final CarrierTrackingPort carriers = mock(CarrierTrackingPort.class);
  private final TrackingPoller poller =
      new TrackingPoller(repo, service, carriers, Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void carrierOutageSchedulesBackoffInsteadOfFailing() {
    ShipmentRow row =
        new ShipmentRow(UUID.randomUUID(), UUID.randomUUID(), CarrierCode.LOTTE, "9999", 2);
    when(carriers.track(any(), any())).thenThrow(new CarrierUnavailableException("down", null));

    poller.pollOne(row);

    verify(service).recordFailure(row);
    verify(service, never()).applySnapshot(any(), any());
  }

  @Test
  void pollDueClaimsBatchAndPollsEachRow() {
    ShipmentRow row =
        new ShipmentRow(UUID.randomUUID(), UUID.randomUUID(), CarrierCode.HANJIN, "1111", 0);
    when(repo.claimDue(any(), any(), anyInt())).thenReturn(List.of(row));
    when(carriers.track(any(), any())).thenThrow(new CarrierUnavailableException("down", null));

    poller.pollDue();

    verify(service).recordFailure(row);
  }
}
