package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.RefundCertificateRequested;
import com.kovil.payment.internal.PaymentRefundAdminRepository.PaymentRow;
import com.kovil.payment.internal.PaymentRefundAdminRepository.RefundRow;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class PaymentRefundAdminServiceTest {

  private static final UUID PAYMENT = UUID.fromString("0190a000-0000-7000-8000-000000000001");
  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000002");
  private static final Actor FINANCE = new Actor(9L, EnumSet.of(Role.ADMIN));

  private final PaymentRefundAdminRepository repository =
      mock(PaymentRefundAdminRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final PaymentRefundAdminService service =
      new PaymentRefundAdminService(repository, events, audit);

  private static PaymentRow payment(long refunded) {
    return new PaymentRow(PAYMENT, ORDER, 42L, 50_000, refunded, "CANCELED", true, Instant.EPOCH);
  }

  @Test
  void resendPublishesCertificateRequestForBuyerAndAudits() {
    when(repository.findPayment(PAYMENT)).thenReturn(Optional.of(payment(20_000)));
    when(repository.refundsOf(PAYMENT))
        .thenReturn(List.of(new RefundRow(UUID.randomUUID(), 20_000, Instant.EPOCH, "AP-123")));

    service.resendCertificate(FINANCE, PAYMENT);

    verify(events)
        .publishEvent(new RefundCertificateRequested(42L, ORDER, 20_000, "AP-123"));
    verify(audit).append(any(AuditEvent.class));
  }

  @Test
  void missingApprovalNumberIsDashed() {
    when(repository.findPayment(PAYMENT)).thenReturn(Optional.of(payment(5_000)));
    when(repository.refundsOf(PAYMENT))
        .thenReturn(List.of(new RefundRow(UUID.randomUUID(), 5_000, Instant.EPOCH, null)));

    service.resendCertificate(FINANCE, PAYMENT);

    verify(events).publishEvent(new RefundCertificateRequested(42L, ORDER, 5_000, "-"));
  }

  @Test
  void resendWithoutRefundIsConflictAndPublishesNothing() {
    when(repository.findPayment(PAYMENT)).thenReturn(Optional.of(payment(0)));
    when(repository.refundsOf(PAYMENT)).thenReturn(List.of());

    assertThatThrownBy(() -> service.resendCertificate(FINANCE, PAYMENT))
        .isInstanceOf(ProblemException.class);
    verify(events, never()).publishEvent(any(Object.class));
  }

  @Test
  void unknownPaymentIsNotFound() {
    when(repository.findPayment(PAYMENT)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.resendCertificate(FINANCE, PAYMENT))
        .isInstanceOf(ProblemException.class);
    verify(events, never()).publishEvent(any(Object.class));
  }
}
