package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.payment.api.PaymentGateway;
import com.kovil.shared.web.ApiException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class TossWebhookServiceTest {

  private static final String BODY =
      """
      {"eventType":"PAYMENT_STATUS_CHANGED","createdAt":"2026-12-07T10:00:00+09:00",
       "data":{"paymentKey":"pk_test_9","orderId":"0190a000-0000-7000-8000-000000000001","status":"DONE"}}
      """;

  private PaymentGateway gateway;
  private WebhookInboxRepository inbox;
  private PaymentReconciler reconciler;
  private TossWebhookService service;
  private final byte[] raw = BODY.getBytes(StandardCharsets.UTF_8);

  @BeforeEach
  void setUp() {
    gateway = mock(PaymentGateway.class);
    inbox = mock(WebhookInboxRepository.class);
    reconciler = mock(PaymentReconciler.class);
    service = new TossWebhookService(gateway, inbox, reconciler, JsonMapper.shared());
  }

  @Test
  void badSignatureIsRejectedAndNothingIsStored() {
    when(gateway.verifyWebhookSignature(raw, "forged")).thenReturn(false);

    assertThatThrownBy(() -> service.receive(raw, "forged")).isInstanceOf(ApiException.class);
    verifyNoInteractions(inbox, reconciler);
  }

  @Test
  void threeReplaysOfOneDeliveryReFetchOnce() {
    when(gateway.verifyWebhookSignature(any(), anyString())).thenReturn(true);
    when(inbox.claim(any(), anyString(), anyString(), any())).thenReturn(true, false, false);

    service.receive(raw, "sig");
    service.receive(raw, "sig");
    service.receive(raw, "sig");

    verify(reconciler, times(1)).syncByPaymentKey("pk_test_9");
    verify(inbox, times(1)).markProcessed(anyString());
    verify(inbox, times(3)).claim(any(), anyString(), anyString(), any());
  }

  @Test
  void malformedBodyIsRejectedAsBadRequest() {
    byte[] junk = "not-json".getBytes(StandardCharsets.UTF_8);
    when(gateway.verifyWebhookSignature(any(), anyString())).thenReturn(true);

    assertThatThrownBy(() -> service.receive(junk, "sig")).isInstanceOf(ApiException.class);
    verify(reconciler, never()).syncByPaymentKey(anyString());
  }
}
