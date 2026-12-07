package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.kovil.notify.internal.DeviceTokenRepository.PendingTicket;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class PushReceiptCheckerTest {

  private final DeviceTokenRepository devices = mock(DeviceTokenRepository.class);

  @SuppressWarnings("unchecked")
  private final PushReceiptChecker checker =
      new PushReceiptChecker(devices, mock(ObjectProvider.class), Clock.systemUTC());

  @Test
  void deviceNotRegisteredRevokesTokenAndDropsTicket() {
    List<PendingTicket> batch = List.of(new PendingTicket("t1", 7L));
    Map<String, ExpoPushGateway.Receipt> receipts =
        Map.of(
            "t1",
            new ExpoPushGateway.Receipt("error", "gone", Map.of("error", "DeviceNotRegistered")));

    checker.prune(batch, receipts);

    verify(devices).revokeById(7L);
    verify(devices).deleteTickets(List.of("t1"));
  }

  @Test
  void okReceiptDropsTicketWithoutRevoking() {
    List<PendingTicket> batch = List.of(new PendingTicket("t2", 8L));

    checker.prune(batch, Map.of("t2", new ExpoPushGateway.Receipt("ok", null, null)));

    verify(devices, never()).revokeById(8L);
    verify(devices).deleteTickets(List.of("t2"));
  }

  @Test
  void pendingReceiptKeepsTicketForNextRound() {
    List<PendingTicket> batch = List.of(new PendingTicket("t3", 9L));

    checker.prune(batch, Map.of());

    verify(devices, never()).deleteTickets(List.of("t3"));
    assertThat(batch).hasSize(1);
  }
}
