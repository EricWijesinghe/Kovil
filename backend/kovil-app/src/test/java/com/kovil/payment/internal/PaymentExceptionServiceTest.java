package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.AdminPaymentDtos.ExceptionRefundBody;
import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.internal.PaymentExceptionRepository.ExceptionRef;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.shared.web.ApiException;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentExceptionServiceTest {

  private static final UUID EXCEPTION = UUID.fromString("0190a000-0000-7000-8000-000000000010");
  private static final UUID ORDER = UUID.fromString("0190a000-0000-7000-8000-000000000002");
  private static final Actor FINANCE = new Actor(9L, EnumSet.of(Role.ADMIN));
  private static final String TOKEN = "fresh-token";

  private final PaymentExceptionRepository repository = mock(PaymentExceptionRepository.class);
  private final PaymentApi payments = mock(PaymentApi.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final StepUpVerifier stepUp = mock(StepUpVerifier.class);
  private final PaymentExceptionService service =
      new PaymentExceptionService(repository, payments, audit, stepUp);

  private static ExceptionRefundBody body(String reason) {
    return new ExceptionRefundBody(reason, null);
  }

  @Test
  void refundWithoutReasonIsRejectedBeforeStepUp() {
    assertThatThrownBy(() -> service.refund(FINANCE, EXCEPTION, body("  "), TOKEN))
        .isInstanceOf(ApiException.class);

    verifyNoInteractions(stepUp, payments);
  }

  @Test
  void refundWithoutStepUpIsRefused() {
    when(stepUp.consume(FINANCE, TOKEN)).thenReturn(false);

    assertThatThrownBy(() -> service.refund(FINANCE, EXCEPTION, body("overpaid"), TOKEN))
        .isInstanceOf(ProblemException.class);

    verifyNoInteractions(repository, payments, audit);
  }

  @Test
  void refundOfResolvedExceptionConflicts() {
    when(stepUp.consume(FINANCE, TOKEN)).thenReturn(true);
    when(repository.findException(EXCEPTION))
        .thenReturn(Optional.of(new ExceptionRef(EXCEPTION, ORDER, 5_000, "REFUNDED")));
    when(repository.markRefunded(EXCEPTION, 9L, "overpaid")).thenReturn(false);

    assertThatThrownBy(() -> service.refund(FINANCE, EXCEPTION, body("overpaid"), TOKEN))
        .isInstanceOf(ProblemException.class);

    verifyNoInteractions(payments, audit);
  }

  @Test
  void refundOfOpenExceptionRefundsThroughLedgerAndAudits() {
    when(stepUp.consume(FINANCE, TOKEN)).thenReturn(true);
    when(repository.findException(EXCEPTION))
        .thenReturn(Optional.of(new ExceptionRef(EXCEPTION, ORDER, 5_000, "OPEN")));
    when(repository.markRefunded(EXCEPTION, 9L, "overpaid")).thenReturn(true);

    service.refund(FINANCE, EXCEPTION, body(" overpaid "), TOKEN);

    verify(payments)
        .refundPartial(eq(ORDER), eq(5_000L), eq(0L), eq("overpaid"), eq(EXCEPTION), any());
    verify(audit)
        .append(
            new AuditEvent(
                9L,
                Role.ADMIN,
                PaymentExceptionService.EXCEPTION_REFUNDED,
                PaymentExceptionService.EXCEPTION_TARGET,
                EXCEPTION.toString(),
                "OPEN",
                "REFUNDED",
                "overpaid"));
  }

  @Test
  void unknownStatusFilterIsRejected() {
    assertThatThrownBy(() -> service.exceptions("DELETED"))
        .isInstanceOf(ApiException.class);
    verifyNoInteractions(repository);
  }
}
