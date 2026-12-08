package com.kovil.payment.internal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.crypto.FieldCipher;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class PaymentApiCancelTest {

  @Test
  void cancelingOrderWhileDepositPendingFailsTheIntent() {
    PaymentRepository repository = mock(PaymentRepository.class);
    PaymentTransitions transitions = mock(PaymentTransitions.class);
    UUID orderId = UUID.randomUUID();
    PaymentRepository.Intent intent =
        new PaymentRepository.Intent(
            UUID.randomUUID(), orderId, 7L, 50_000L, "WAITING_FOR_DEPOSIT", Instant.now());
    when(repository.findIntentByOrder(orderId)).thenReturn(Optional.of(intent));

    new PaymentApiImpl(
            repository,
            transitions,
            mock(ApplicationEventPublisher.class),
            mock(FieldCipher.class),
            Clock.systemUTC(),
            mock(TossCheckoutParamsFactory.class))
        .cancelForOrder(orderId, "BUYER_CANCEL");

    verify(transitions).markFailed(intent, "ORDER_CANCELED");
  }
}
