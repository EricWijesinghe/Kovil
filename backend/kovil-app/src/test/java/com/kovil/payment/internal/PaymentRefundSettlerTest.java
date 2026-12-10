package com.kovil.payment.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.PaymentGatewayUnavailableException;
import com.kovil.payment.api.PaymentRejectedException;
import com.kovil.payment.internal.PaymentRepository.PendingRefund;
import com.kovil.shared.crypto.FieldCipher;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** The PG call happens outside a transaction; the row is finalized in its own transaction. */
class PaymentRefundSettlerTest {

  private static final UUID REFUND = UUID.randomUUID();
  private static final UUID PAYMENT = UUID.randomUUID();
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-08T03:00:00Z"), ZoneOffset.UTC);

  private final PaymentRepository repository = mock(PaymentRepository.class);
  private final PaymentGateway gateway = mock(PaymentGateway.class);
  private final PaymentRefundSettler settler =
      new PaymentRefundSettler(
          repository,
          gateway,
          new TransactionTemplate(mock(PlatformTransactionManager.class)),
          mock(AuditWriter.class),
          mock(FieldCipher.class),
          CLOCK,
          mock(ApplicationEventPublisher.class));

  private void pendingRefund() {
    when(repository.findRefund(REFUND))
        .thenReturn(
            Optional.of(
                new PendingRefund(
                    REFUND, PAYMENT, 11L, 10_000L, "RETURN", "PENDING", "pk_1", null)));
  }

  @Test
  void settledRefundIsKeyedByRefundIdAndFinalized() {
    pendingRefund();

    settler.settle(REFUND);

    verify(gateway).cancel("pk_1", "RETURN", 10_000L, REFUND, null);
    verify(repository).markRefundDone(REFUND, null);
  }

  @Test
  void settledRefundKeepsThePgCancelApprovalNo() {
    pendingRefund();
    when(gateway.cancel("pk_1", "RETURN", 10_000L, REFUND, null))
        .thenReturn(
            new GatewayPayment(
                "pk_1",
                UUID.randomUUID(),
                "DONE",
                10_000L,
                "CARD",
                null,
                null,
                null,
                null,
                null,
                "APV-42",
                null,
                null));

    settler.settle(REFUND);

    verify(repository).markRefundDone(REFUND, "APV-42");
  }

  @Test
  void outageLeavesRowPendingForTheReconciler() {
    pendingRefund();
    doThrow(new PaymentGatewayUnavailableException("down", null))
        .when(gateway)
        .cancel(anyString(), anyString(), any(long.class), any(), any());

    settler.settle(REFUND);

    verify(repository, never()).markRefundDone(any(), any());
    verify(repository, never()).failRefund(any(), any(), any(long.class));
  }

  @Test
  void rejectionReleasesTheReservation() {
    pendingRefund();
    doThrow(new PaymentRejectedException("ALREADY_CANCELED", "already canceled"))
        .when(gateway)
        .cancel(anyString(), anyString(), any(long.class), any(), any());
    when(repository.failRefund(eq(REFUND), eq(PAYMENT), eq(10_000L))).thenReturn(true);

    settler.settle(REFUND);

    verify(repository).failRefund(REFUND, PAYMENT, 10_000L);
    verify(repository, never()).markRefundDone(any(), any());
  }

  @Test
  void alreadySettledRefundIsNotSentAgain() {
    when(repository.findRefund(REFUND))
        .thenReturn(
            Optional.of(
                new PendingRefund(REFUND, PAYMENT, 11L, 10_000L, "RETURN", "DONE", "pk_1", null)));

    settler.settle(REFUND);

    verify(gateway, never()).cancel(anyString(), anyString(), any(long.class), any(), any());
  }
}
