package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.payment.api.PaymentDtos.ConfirmRequest;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

class PaymentConfirmServiceTest {

  private static final long BUYER = 11L;
  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000001");
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC);
  private static final long INTENT_AMOUNT = 50_000L;

  private PaymentTransitions transitions;
  private PaymentGateway gateway;
  private PaymentConfirmService service;

  @BeforeEach
  void setUp() {
    PaymentRepository repository = mock(PaymentRepository.class);
    transitions = mock(PaymentTransitions.class);
    gateway = mock(PaymentGateway.class);
    service =
        new PaymentConfirmService(repository, transitions, gateway, CLOCK, JsonMapper.shared());
    when(repository.findIntentByOrder(ORDER))
        .thenReturn(
            Optional.of(
                new Intent(
                    UUID.randomUUID(),
                    ORDER,
                    BUYER,
                    INTENT_AMOUNT,
                    "CREATED",
                    Instant.parse("2026-12-07T00:10:00Z"))));
  }

  @Test
  void amountMismatchIsRejectedBeforeAnyTossCall() {
    ConfirmRequest tampered = new ConfirmRequest("pk_test_1", ORDER, 1_000L);

    assertThatThrownBy(() -> service.confirm(BUYER, tampered))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status().value()).isEqualTo(422);
              assertThat(e.code()).isEqualTo(PaymentErrors.PAYMENT_AMOUNT_MISMATCH);
            });
    verify(gateway, never()).confirm(anyString(), any(), anyLong(), any());
    verify(transitions).recordAmountMismatch(anyLong(), any(), anyLong());
  }

  @Test
  void otherBuyersOrderLooksLikeNotFound() {
    ConfirmRequest request = new ConfirmRequest("pk_test_1", ORDER, INTENT_AMOUNT);

    assertThatThrownBy(() -> service.confirm(BUYER + 1, request))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.NOT_FOUND));
    verify(gateway, never()).confirm(anyString(), any(), anyLong(), any());
  }
}
