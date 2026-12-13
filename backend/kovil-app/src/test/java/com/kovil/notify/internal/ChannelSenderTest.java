package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import com.kovil.notify.api.TemplateKey;
import com.kovil.notify.internal.DeviceTokenRepository.DeviceToken;
import com.kovil.notify.internal.email.EmailRenderer;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ChannelSenderTest {

  private static final QueuedMessage MESSAGE =
      new QueuedMessage(
          UUID.randomUUID(),
          1L,
          NotifyCategory.SERVICE,
          TemplateKey.ORDER_SHIPPED,
          "ko",
          Map.of("orderNo", "1", "trackingNo", "T"),
          0);
  private static final Recipient TO = new Recipient("+821012345678", null, "ko");
  private static final TemplateCatalog.Rendered TEXT =
      new TemplateCatalog.Rendered("title", "body");
  private static final EmailRenderer EMAILS = new EmailRenderer();
  private static final EmailSuppressionRepository SUPPRESSIONS =
      mock(EmailSuppressionRepository.class);
  private static final UnsubscribeTokens UNSUBSCRIBE = mock(UnsubscribeTokens.class);
  private static final WebPushFanout NO_WEB_PUSH = mock(WebPushFanout.class);

  @Test
  void alimtalkWithoutApprovedTemplateFailsSoChainFallsBackToSms() {
    ChannelSender sender = sender(List.of(), new AlimtalkTemplates(Map.of()));

    assertThatThrownBy(() -> sender.send(NotifyChannel.ALIMTALK, MESSAGE, TO, TEXT))
        .isInstanceOf(DeliveryException.class)
        .hasMessageContaining("template");
  }

  @Test
  void alimtalkPassesTemplateCodeAndVariablesToGateway() {
    DeliveryGateway gateway = mock(DeliveryGateway.class);
    when(gateway.channel()).thenReturn(NotifyChannel.ALIMTALK);
    when(gateway.send(org.mockito.ArgumentMatchers.any())).thenReturn("kakao-1");
    AlimtalkTemplates templates =
        new AlimtalkTemplates(Map.of("ko", Map.of(TemplateKey.ORDER_SHIPPED, "KA01TP-9")));

    String id = sender(List.of(gateway), templates).send(NotifyChannel.ALIMTALK, MESSAGE, TO, TEXT);

    assertThat(id).isEqualTo("kakao-1");
    verify(gateway)
        .send(
            new Outbound(
                NotifyChannel.ALIMTALK,
                "+821012345678",
                "title",
                "body",
                "KA01TP-9",
                MESSAGE.variables()));
  }

  @Test
  void pushFansOutToEveryActiveTokenAndRecordsTickets() {
    DeliveryGateway push = mock(DeliveryGateway.class);
    when(push.channel()).thenReturn(NotifyChannel.PUSH);
    when(push.send(org.mockito.ArgumentMatchers.any())).thenReturn("ticket");
    DeviceTokenRepository devices = mock(DeviceTokenRepository.class);
    when(devices.activeFor(1L))
        .thenReturn(
            List.of(
                new DeviceToken(5L, "ExponentPushToken[a]"),
                new DeviceToken(6L, "ExponentPushToken[b]")));

    new ChannelSender(
            List.of(push),
            devices,
            new AlimtalkTemplates(Map.of()),
            new FakeIntegrationCredentials(),
            EMAILS,
            SUPPRESSIONS,
            UNSUBSCRIBE,
            NO_WEB_PUSH)
        .send(NotifyChannel.PUSH, MESSAGE, TO, TEXT);

    verify(push, org.mockito.Mockito.times(2)).send(org.mockito.ArgumentMatchers.any());
    verify(devices).recordTicket(5L, "ticket");
    verify(devices).recordTicket(6L, "ticket");
  }

  @Test
  void pushWithNoActiveTokenFailsSoChainFallsThrough() {
    DeviceTokenRepository devices = mock(DeviceTokenRepository.class);
    when(devices.activeFor(anyLong())).thenReturn(List.of());

    assertThatThrownBy(
            () ->
                new ChannelSender(
                        List.of(),
                        devices,
                        new AlimtalkTemplates(Map.of()),
                        new FakeIntegrationCredentials(),
                        EMAILS,
                        SUPPRESSIONS,
                        UNSUBSCRIBE,
                        NO_WEB_PUSH)
                    .send(NotifyChannel.PUSH, MESSAGE, TO, TEXT))
        .isInstanceOf(DeliveryException.class);
  }

  @Test
  void pushReachesAnInstalledPwaWhenThereIsNoAppToken() {
    DeviceTokenRepository devices = mock(DeviceTokenRepository.class);
    when(devices.activeFor(anyLong())).thenReturn(List.of());
    WebPushFanout web = mock(WebPushFanout.class);
    List<WebPushSubscriptionRepository.Subscription> subs =
        List.of(
            new WebPushSubscriptionRepository.Subscription(
                9L, "https://fcm.googleapis.com/fcm/send/x", "k", "a"));
    when(web.targets(1L)).thenReturn(subs);
    when(web.deliver(subs, "title", "body")).thenReturn("webpush:9");

    String id =
        new ChannelSender(
                List.of(),
                devices,
                new AlimtalkTemplates(Map.of()),
                new FakeIntegrationCredentials(),
                EMAILS,
                SUPPRESSIONS,
                UNSUBSCRIBE,
                web)
            .send(NotifyChannel.PUSH, MESSAGE, TO, TEXT);

    assertThat(id).isEqualTo("webpush:9");
  }

  @Test
  void suppressedAddressFailsSoChainMovesOn() {
    DeliveryGateway email = mock(DeliveryGateway.class);
    when(email.channel()).thenReturn(NotifyChannel.EMAIL);
    Recipient mailOnly = new Recipient(null, "buyer@example.com", "ko");
    when(SUPPRESSIONS.isSuppressed("buyer@example.com")).thenReturn(true);

    assertThatThrownBy(
            () ->
                sender(List.of(email), new AlimtalkTemplates(Map.of()))
                    .send(NotifyChannel.EMAIL, MESSAGE, mailOnly, TEXT))
        .isInstanceOf(DeliveryException.class)
        .hasMessageContaining("suppressed");
    verify(email, org.mockito.Mockito.never()).send(org.mockito.ArgumentMatchers.any());
  }

  private static ChannelSender sender(List<DeliveryGateway> gateways, AlimtalkTemplates templates) {
    return new ChannelSender(
        gateways,
        mock(DeviceTokenRepository.class),
        templates,
        new FakeIntegrationCredentials(),
        EMAILS,
        SUPPRESSIONS,
        UNSUBSCRIBE,
        NO_WEB_PUSH);
  }
}
