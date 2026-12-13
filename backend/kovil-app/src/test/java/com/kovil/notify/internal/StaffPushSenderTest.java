package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import com.kovil.notify.internal.DeviceTokenRepository.DeviceToken;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class StaffPushSenderTest {

  private final DeliveryGateway push = mock(DeliveryGateway.class);
  private final DeliveryGateway sms = mock(DeliveryGateway.class);
  private final DeviceTokenRepository devices = mock(DeviceTokenRepository.class);

  private StaffPushSender sender() {
    when(push.channel()).thenReturn(NotifyChannel.PUSH);
    when(sms.channel()).thenReturn(NotifyChannel.SMS);
    return new StaffPushSender(List.of(sms, push), devices);
  }

  @Test
  void sendsToEveryActiveDeviceWithTheRouteDataAndRecordsTickets() {
    StaffPushSender sender = sender();
    when(devices.activeFor(5L)).thenReturn(List.of(new DeviceToken(1, "tok-a")));
    when(devices.activeFor(6L))
        .thenReturn(List.of(new DeviceToken(2, "tok-b"), new DeviceToken(3, "tok-c")));
    when(push.send(any())).thenReturn("t1", "t2", "t3");

    int sent = sender.push(List.of(5L, 6L), "title", "body", Map.of("route", "/chats"));

    assertThat(sent).isEqualTo(3);
    ArgumentCaptor<Outbound> out = ArgumentCaptor.forClass(Outbound.class);
    verify(push, org.mockito.Mockito.times(3)).send(out.capture());
    assertThat(out.getAllValues())
        .allSatisfy(
            o -> {
              assertThat(o.channel()).isEqualTo(NotifyChannel.PUSH);
              assertThat(o.variables()).isEqualTo(Map.of("route", "/chats"));
            });
    verify(devices).recordTicket(3, "t3");
    verify(sms, org.mockito.Mockito.never()).send(any());
  }

  @Test
  void oneFailingDeviceDoesNotStopTheOthersAndNeverFallsBackToSms() {
    StaffPushSender sender = sender();
    when(devices.activeFor(5L))
        .thenReturn(List.of(new DeviceToken(1, "tok-a"), new DeviceToken(2, "tok-b")));
    when(push.send(any())).thenThrow(new DeliveryException("expo: bad")).thenReturn("t2");

    assertThat(sender.push(List.of(5L), "t", "b", Map.of())).isEqualTo(1);
    verify(sms, org.mockito.Mockito.never()).send(any());
  }
}
