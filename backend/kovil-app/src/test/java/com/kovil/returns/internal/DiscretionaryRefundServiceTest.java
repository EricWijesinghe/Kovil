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

import com.kovil.returns.api.ReturnDtos.DiscretionaryRefundView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class DiscretionaryRefundServiceTest {

  private static final long STAFF = 7L;
  private static final long FINANCE = 9L;
  private static final long AMOUNT = 58_920L;
  private static final Instant NOW = Instant.parse("2026-12-09T01:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

  private final UUID returnId = UUID.randomUUID();
  private final UUID orderId = UUID.randomUUID();
  private final UUID requestId = UUID.randomUUID();
  private final DiscretionaryRefundRepository repo = mock(DiscretionaryRefundRepository.class);
  private final ReturnRepository returns = mock(ReturnRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final StepUpVerifier stepUp = mock(StepUpVerifier.class);
  private final DiscretionaryRefundService service =
      new DiscretionaryRefundService(repo, returns, events, mock(FieldCipher.class), stepUp, CLOCK);

  private static Actor actor(long id) {
    return new Actor(id, Set.of(Role.FINANCE));
  }

  private ReturnRow row(ReturnStatus status, Instant helpRequestedAt) {
    return new ReturnRow(
        returnId,
        orderId,
        UUID.randomUUID(),
        UUID.randomUUID(),
        1L,
        2L,
        ReturnKind.RETURN,
        ReturnReason.NOT_AS_DESCRIBED,
        1,
        null,
        status,
        null,
        null,
        null,
        null,
        NOW,
        null,
        "착용 흔적",
        helpRequestedAt,
        null,
        null,
        null,
        null,
        null,
        null);
  }

  private DiscretionaryRefundView view(String status, long requestedBy) {
    return new DiscretionaryRefundView(
        requestId, returnId, orderId, AMOUNT, "claim", status, requestedBy, NOW, null, null, null);
  }

  @Test
  void requestNeedsHelpRequestedRejectedReturn() {
    when(returns.findById(returnId)).thenReturn(Optional.of(row(ReturnStatus.REJECTED, null)));

    assertThatThrownBy(() -> service.request(STAFF, returnId, AMOUNT, "reason"))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insert(any(), any(), any(), anyLong(), anyString(), anyLong(), any());
  }

  @Test
  void requestRejectsWhenOneIsAlreadyOpen() {
    when(returns.findById(returnId)).thenReturn(Optional.of(row(ReturnStatus.REJECTED, NOW)));
    when(repo.hasOpenRequest(returnId)).thenReturn(true);

    assertThatThrownBy(() -> service.request(STAFF, returnId, AMOUNT, "reason"))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void requestInsertsPendingRequestForRejectedClaim() {
    when(returns.findById(returnId)).thenReturn(Optional.of(row(ReturnStatus.REJECTED, NOW)));
    when(repo.findForUpdate(any())).thenReturn(Optional.of(view("PENDING", STAFF)));

    service.request(STAFF, returnId, AMOUNT, "reason");

    verify(repo)
        .insert(any(), eq(returnId), eq(orderId), eq(AMOUNT), eq("reason"), eq(STAFF), eq(NOW));
  }

  @Test
  void approvePublishesRefundEventForTheClaimAmount() {
    when(repo.findForUpdate(requestId))
        .thenReturn(Optional.of(view("PENDING", STAFF)))
        .thenReturn(Optional.of(view("APPROVED", STAFF)));
    when(returns.findById(returnId)).thenReturn(Optional.of(row(ReturnStatus.REJECTED, NOW)));

    when(stepUp.consume(actor(FINANCE), "fresh")).thenReturn(true);

    DiscretionaryRefundView out = service.approve(actor(FINANCE), requestId, "ok", "fresh");

    assertThat(out.status()).isEqualTo("APPROVED");
    verify(repo).decide(requestId, "APPROVED", FINANCE, "ok", NOW);
    ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
    verify(events).publishEvent(event.capture());
    ReturnRefundRequested refund = (ReturnRefundRequested) event.getValue();
    assertThat(refund.refundKrw()).isEqualTo(AMOUNT);
    assertThat(refund.grossKrw()).isEqualTo(AMOUNT);
    assertThat(refund.recoveryKrw()).isZero();
    assertThat(refund.returnId()).isEqualTo(returnId);
  }

  @Test
  void requesterCannotApproveOwnRequest() {
    when(repo.findForUpdate(requestId)).thenReturn(Optional.of(view("PENDING", STAFF)));

    when(stepUp.consume(actor(STAFF), "fresh")).thenReturn(true);

    assertThatThrownBy(() -> service.approve(actor(STAFF), requestId, null, "fresh"))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).decide(any(), anyString(), anyLong(), any(), any());
    verify(events, never()).publishEvent(any());
  }

  @Test
  void approveWithoutFreshStepUpMovesNoMoney() {
    when(stepUp.consume(actor(FINANCE), null)).thenReturn(false);
    when(stepUp.consume(actor(FINANCE), "spent")).thenReturn(false);

    for (String token : new String[] {null, "spent"}) {
      assertThatThrownBy(() -> service.approve(actor(FINANCE), requestId, "ok", token))
          .isInstanceOf(ProblemException.class)
          .hasMessageContaining("step-up");
    }
    verify(repo, never()).findForUpdate(any());
    verify(repo, never()).decide(any(), anyString(), anyLong(), any(), any());
    verify(events, never()).publishEvent(any());
  }

  @Test
  void decidedRequestCannotBeDecidedAgain() {
    when(repo.findForUpdate(requestId)).thenReturn(Optional.of(view("REJECTED", STAFF)));

    assertThatThrownBy(() -> service.reject(FINANCE, requestId, null))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void rejectRecordsDecisionWithoutRefund() {
    when(repo.findForUpdate(requestId))
        .thenReturn(Optional.of(view("PENDING", STAFF)))
        .thenReturn(Optional.of(view("REJECTED", STAFF)));

    service.reject(FINANCE, requestId, "no");

    verify(repo).decide(requestId, "REJECTED", FINANCE, "no", NOW);
    verify(events, never()).publishEvent(any());
  }

  @Test
  void listClampsLimit() {
    when(repo.list(null, 100)).thenReturn(List.of());

    assertThat(service.list(null, 5000)).isEmpty();
  }
}
