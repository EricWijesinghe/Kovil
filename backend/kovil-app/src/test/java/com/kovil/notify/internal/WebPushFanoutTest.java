package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.internal.WebPushSubscriptionRepository.Subscription;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class WebPushFanoutTest {

  private final WebPushSubscriptionRepository subscriptions =
      mock(WebPushSubscriptionRepository.class);
  private final WebPushSender sender = mock(WebPushSender.class);
  private final WebPushFanout fanout =
      new WebPushFanout(subscriptions, sender, JsonMapper.builder().build());

  private static final Subscription LIVE =
      new Subscription(1L, "https://fcm.googleapis.com/a", "k", "a");
  private static final Subscription EXPIRED =
      new Subscription(2L, "https://fcm.googleapis.com/b", "k", "a");

  @Test
  void noTargetsWhenWebPushIsOff() {
    when(sender.enabled()).thenReturn(false);

    assertThat(fanout.targets(1L)).isEmpty();
    verify(subscriptions, never()).activeFor(1L);
  }

  @Test
  void expiredSubscriptionsAreRevokedAndLiveOnesCount() {
    when(sender.send(eq(LIVE.endpoint()), anyString(), anyString(), anyString()))
        .thenReturn(WebPushSender.Result.SENT);
    when(sender.send(eq(EXPIRED.endpoint()), anyString(), anyString(), anyString()))
        .thenReturn(WebPushSender.Result.GONE);

    String id = fanout.deliver(List.of(EXPIRED, LIVE), "Shipped", "Your order is on its way");

    assertThat(id).isEqualTo("webpush:1");
    verify(subscriptions).revokeById(2L);
    verify(sender)
        .send(
            eq(LIVE.endpoint()),
            eq("k"),
            eq("a"),
            eq("{\"title\":\"Shipped\",\"body\":\"Your order is on its way\",\"url\":\"/inbox\"}"));
  }

  @Test
  void failsWhenNothingWasAcceptedSoEmailTakesOver() {
    when(sender.send(anyString(), anyString(), anyString(), anyString()))
        .thenReturn(WebPushSender.Result.GONE);

    assertThatThrownBy(() -> fanout.deliver(List.of(EXPIRED), "t", "b"))
        .isInstanceOf(DeliveryException.class);
  }

  @Test
  void longTextIsClippedToFitOneRecord() {
    when(sender.send(anyString(), anyString(), anyString(), anyString()))
        .thenReturn(WebPushSender.Result.SENT);
    String body = "가".repeat(5_000);

    fanout.deliver(List.of(LIVE), "t", body);

    org.mockito.ArgumentCaptor<String> payload = org.mockito.ArgumentCaptor.forClass(String.class);
    verify(sender).send(eq(LIVE.endpoint()), eq("k"), eq("a"), payload.capture());
    assertThat(payload.getValue().getBytes(java.nio.charset.StandardCharsets.UTF_8).length)
        .isLessThan(3_900);
  }
}
