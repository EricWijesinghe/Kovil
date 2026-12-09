package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.payment.api.PaymentApi;
import com.kovil.returns.api.ForcedRefundDtos.DecisionRequest;
import com.kovil.returns.api.ForcedRefundDtos.ForcedRefundRequest;
import com.kovil.returns.api.ForcedRefundDtos.ForcedRefundView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ForcedRefundServiceTest {

  private static final UUID RETURN = UUID.randomUUID();
  private static final UUID ORDER = UUID.randomUUID();
  private static final UUID REQUEST = UUID.randomUUID();
  private static final long CS = 1L;
  private static final long FINANCE = 2L;
  private static final String TOKEN = "step-up";

  private ForcedRefundRepository repo;
  private ReturnRepository returns;
  private PaymentApi payments;
  private StepUpVerifier stepUp;
  private ForcedRefundService service;

  @BeforeEach
  void setUp() {
    repo = mock(ForcedRefundRepository.class);
    returns = mock(ReturnRepository.class);
    payments = mock(PaymentApi.class);
    stepUp = mock(StepUpVerifier.class);
    service = new ForcedRefundService(repo, returns, payments, mock(AuditWriter.class), stepUp);
  }

  @Test
  void csRequestStoresPendingRefundOnTheReturnsOrder() {
    ReturnRow ret = returnRow();
    when(returns.findById(RETURN)).thenReturn(Optional.of(ret));
    when(repo.hasPending(RETURN)).thenReturn(false);
    when(repo.find(any())).thenReturn(Optional.of(view("PENDING", CS, null)));

    ForcedRefundView view =
        service.request(cs(), RETURN, new ForcedRefundRequest(58_920, "fit issue"));

    verify(repo).insert(any(), eq(RETURN), eq(ORDER), eq(58_920L), eq("fit issue"), eq(CS));
    assertThat(view.status()).isEqualTo("PENDING");
  }

  @Test
  void blankReasonIsRejectedBeforeAnyWrite() {
    assertThatThrownBy(() -> service.request(cs(), RETURN, new ForcedRefundRequest(1, "   ")))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insert(any(), any(), any(), anyLong(), anyString(), anyLong());
  }

  @Test
  void secondPendingRequestForSameReturnConflicts() {
    when(returns.findById(RETURN)).thenReturn(Optional.of(returnRow()));
    when(repo.hasPending(RETURN)).thenReturn(true);

    assertThatThrownBy(() -> service.request(cs(), RETURN, new ForcedRefundRequest(1, "x")))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insert(any(), any(), any(), anyLong(), anyString(), anyLong());
  }

  @Test
  void approvalWithoutStepUpIsRefused() {
    when(stepUp.consume(finance(), TOKEN)).thenReturn(false);

    assertThatThrownBy(() -> service.approve(finance(), REQUEST, TOKEN))
        .isInstanceOf(ProblemException.class);
    verify(payments, never()).refundPartial(any(), anyLong(), anyLong(), anyString(), any(), any());
  }

  @Test
  void requesterCannotApproveOwnRequest() {
    when(stepUp.consume(cs(), TOKEN)).thenReturn(true);
    when(repo.find(REQUEST)).thenReturn(Optional.of(view("PENDING", CS, null)));

    assertThatThrownBy(() -> service.approve(cs(), REQUEST, TOKEN))
        .isInstanceOf(ProblemException.class);
    verify(payments, never()).refundPartial(any(), anyLong(), anyLong(), anyString(), any(), any());
  }

  @Test
  void financeApprovalRunsOneFullRefundOnTheOrder() {
    when(stepUp.consume(finance(), TOKEN)).thenReturn(true);
    when(repo.find(REQUEST)).thenReturn(Optional.of(view("PENDING", CS, null)));
    when(repo.decide(REQUEST, "APPROVED", FINANCE, null)).thenReturn(true);

    service.approve(finance(), REQUEST, TOKEN);

    verify(payments).refundPartial(ORDER, 58_920L, 0L, "fit issue", REQUEST, null);
  }

  @Test
  void rejectNeedsReasonAndDecidesPendingOnly() {
    when(repo.find(REQUEST)).thenReturn(Optional.of(view("PENDING", CS, null)));
    when(repo.decide(REQUEST, "REJECTED", FINANCE, "no basis")).thenReturn(true);

    service.reject(finance(), REQUEST, new DecisionRequest("no basis"));

    verify(repo).decide(REQUEST, "REJECTED", FINANCE, "no basis");
    verify(payments, never()).refundPartial(any(), anyLong(), anyLong(), anyString(), any(), any());
  }

  @Test
  void unknownStatusFilterIsRejected() {
    assertThatThrownBy(() -> service.list("LOST")).isInstanceOf(ApiException.class);
  }

  private static Actor cs() {
    return new Actor(CS, Set.of());
  }

  private static Actor finance() {
    return new Actor(FINANCE, Set.of());
  }

  private static ReturnRow returnRow() {
    return new ReturnRow(
        RETURN,
        ORDER,
        UUID.randomUUID(),
        UUID.randomUUID(),
        9L,
        8L,
        ReturnKind.RETURN,
        ReturnReason.NOT_AS_DESCRIBED,
        1,
        null,
        ReturnStatus.REJECTED,
        null,
        null,
        null,
        null,
        Instant.now(),
        null,
        null,
        Instant.now());
  }

  private static ForcedRefundView view(String status, long requestedBy, Long decidedBy) {
    return new ForcedRefundView(
        REQUEST,
        RETURN,
        ORDER,
        58_920L,
        "fit issue",
        status,
        requestedBy,
        Instant.now(),
        decidedBy,
        null,
        null);
  }
}
