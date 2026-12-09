package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.AdminRefundDtos.PgCancelCheck;
import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.RefundCertificateRequested;
import com.kovil.payment.internal.PaymentRefundAdminRepository.PaymentRow;
import com.kovil.payment.internal.PaymentRefundAdminRepository.RefundRow;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.time.Clock;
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

  private final PaymentRefundAdminRepository repository = mock(PaymentRefundAdminRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final PaymentGateway gateway = mock(PaymentGateway.class);
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-21T03:00:00Z"), BusinessDays.KST);
  private final PaymentRefundAdminService service =
      new PaymentRefundAdminService(repository, events, audit, gateway, clock);

  private static PaymentRow payment(long refunded) {
    return new PaymentRow(PAYMENT, ORDER, 42L, 50_000, refunded, "CANCELED", true, Instant.EPOCH);
  }

  @Test
  void resendPublishesCertificateRequestForBuyerAndAudits() {
    when(repository.findPayment(PAYMENT)).thenReturn(Optional.of(payment(20_000)));
    when(repository.refundsOf(PAYMENT))
        .thenReturn(List.of(new RefundRow(UUID.randomUUID(), 20_000, Instant.EPOCH, "AP-123")));

    service.resendCertificate(FINANCE, PAYMENT);

    verify(events).publishEvent(new RefundCertificateRequested(42L, ORDER, 20_000, "AP-123"));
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

  @Test
  void pgCheckAsksThePgAfterTenBusinessDaysForOverseasCard() {
    Instant refundedOn = Instant.parse("2026-12-07T01:00:00Z");
    when(repository.findPayment(PAYMENT)).thenReturn(Optional.of(payment(20_000)));
    when(repository.refundsOf(PAYMENT))
        .thenReturn(List.of(new RefundRow(UUID.randomUUID(), 20_000, refundedOn, "AP-1")));
    when(repository.paymentKeyOf(PAYMENT)).thenReturn(Optional.of("pk_test"));
    when(gateway.fetchByPaymentKey("pk_test"))
        .thenReturn(new GatewayPayment("pk_test", ORDER, "PARTIAL_CANCELED", 50_000, "CARD", null));

    PgCancelCheck check = service.pgCancelCheck(PAYMENT);

    assertThat(check.eligible()).isTrue();
    assertThat(check.businessDaysElapsed()).isEqualTo(10);
    assertThat(check.pgStatus()).isEqualTo("PARTIAL_CANCELED");
  }

  @Test
  void pgCheckBeforeTenBusinessDaysDoesNotReachThePg() {
    Instant refundedOn = Instant.parse("2026-12-18T01:00:00Z");
    when(repository.findPayment(PAYMENT)).thenReturn(Optional.of(payment(20_000)));
    when(repository.refundsOf(PAYMENT))
        .thenReturn(List.of(new RefundRow(UUID.randomUUID(), 20_000, refundedOn, "AP-1")));

    PgCancelCheck check = service.pgCancelCheck(PAYMENT);

    assertThat(check.eligible()).isFalse();
    assertThat(check.pgStatus()).isNull();
    verify(gateway, never()).fetchByPaymentKey(any());
  }

  @Test
  void pgCheckForDomesticCardDoesNotReachThePg() {
    Instant refundedOn = Instant.parse("2026-12-01T01:00:00Z");
    when(repository.findPayment(PAYMENT))
        .thenReturn(
            Optional.of(
                new PaymentRow(
                    PAYMENT, ORDER, 42L, 50_000, 20_000, "CANCELED", false, Instant.EPOCH)));
    when(repository.refundsOf(PAYMENT))
        .thenReturn(List.of(new RefundRow(UUID.randomUUID(), 20_000, refundedOn, "AP-1")));

    assertThat(service.pgCancelCheck(PAYMENT).eligible()).isFalse();
    verify(gateway, never()).fetchByPaymentKey(any());
  }

  @Test
  void pgCheckWithoutRefundIsRefused() {
    when(repository.findPayment(PAYMENT)).thenReturn(Optional.of(payment(0)));
    when(repository.refundsOf(PAYMENT)).thenReturn(List.of());

    assertThatThrownBy(() -> service.pgCancelCheck(PAYMENT)).isInstanceOf(ProblemException.class);
  }
}
