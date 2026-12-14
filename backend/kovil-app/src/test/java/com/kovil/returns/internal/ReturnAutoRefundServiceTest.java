package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** BR-30: RECEIVED returns the seller left undecided for 3 business days refund automatically. */
class ReturnAutoRefundServiceTest {

  // Arrived Mon 2027-03-01 10:00 KST; due Fri 2027-03-05 00:00 KST (2027-03-04T15:00Z).
  private static final Instant ARRIVED = Instant.parse("2027-03-01T01:00:00Z");
  private static final Instant DUE = Instant.parse("2027-03-04T15:00:00Z");
  private static final UUID ID = UUID.randomUUID();

  private final ReturnRepository repo = mock(ReturnRepository.class);
  private final ReturnRefunder refunder = mock(ReturnRefunder.class);
  private final NotifyApi notify = mock(NotifyApi.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final ReturnAutoRefundService service =
      new ReturnAutoRefundService(repo, refunder, notify, audit, "");

  @Test
  void dueReturnIsRefundedThroughTheInspectionPathAuditedAndBothSidesTold() {
    ReturnRow row = ReturnTestRows.row(ID, ReturnKind.RETURN, ReturnStatus.RECEIVED, ARRIVED);
    when(repo.lockById(ID)).thenReturn(Optional.of(row));
    when(refunder.refund(row, ReturnAutoRefundService.NOTE)).thenReturn(27_000L);
    when(repo.orderNo(ReturnTestRows.ORDER)).thenReturn(Optional.of("KV-1"));

    boolean refunded = service.refundIfDue(ID, DUE);

    assertThat(refunded).isTrue();
    verify(refunder).refund(row, ReturnAutoRefundService.NOTE);
    Map<String, String> vars = Map.of("orderNo", "KV-1", "amount", "27000");
    verify(notify)
        .enqueue(
            ReturnTestRows.BUYER, NotifyCategory.SERVICE, TemplateKey.RETURN_AUTO_REFUNDED, vars);
    verify(notify)
        .enqueue(
            ReturnTestRows.SELLER, NotifyCategory.SERVICE, TemplateKey.RETURN_AUTO_REFUNDED, vars);
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo(ReturnAutoRefundService.AUDIT_ACTION);
    assertThat(event.getValue().actorId()).isNull();
    assertThat(event.getValue().targetType()).isEqualTo("return_request");
    assertThat(event.getValue().targetId()).isEqualTo(ID.toString());
    assertThat(event.getValue().after()).contains("\"refundKrw\":27000");
  }

  @Test
  void notYetDueIsLeftForTheSeller() {
    when(repo.lockById(ID))
        .thenReturn(
            Optional.of(ReturnTestRows.row(ID, ReturnKind.RETURN, ReturnStatus.RECEIVED, ARRIVED)));

    assertThat(service.refundIfDue(ID, DUE.minusSeconds(1))).isFalse();

    verifyNoInteractions(refunder, notify, audit);
  }

  @Test
  void sellerDecisionFirstWinsSoNothingIsRefundedTwice() {
    when(repo.lockById(ID))
        .thenReturn(
            Optional.of(
                ReturnTestRows.row(ID, ReturnKind.RETURN, ReturnStatus.COMPLETED, ARRIVED)));

    assertThat(service.refundIfDue(ID, DUE)).isFalse();

    verifyNoInteractions(refunder, notify, audit);
  }

  @Test
  void exchangesAndRowsWithoutArrivalAreNeverAutoRefunded() {
    when(repo.lockById(ID))
        .thenReturn(
            Optional.of(
                ReturnTestRows.row(ID, ReturnKind.EXCHANGE, ReturnStatus.RECEIVED, ARRIVED)))
        .thenReturn(
            Optional.of(ReturnTestRows.row(ID, ReturnKind.RETURN, ReturnStatus.RECEIVED, null)))
        .thenReturn(Optional.empty());

    assertThat(service.refundIfDue(ID, DUE)).isFalse();
    assertThat(service.refundIfDue(ID, DUE)).isFalse();
    assertThat(service.refundIfDue(ID, DUE)).isFalse();

    verify(refunder, never()).refund(any(), any());
    verify(notify, never()).enqueue(any(Long.class), any(), any(), anyMap());
  }

  @Test
  void duePageStopsAtTheFirstRowNotYetDue() {
    UUID due = UUID.randomUUID();
    UUID notDue = UUID.randomUUID();
    Instant now = DUE;
    when(repo.receivedReturnsArrivedBefore(
            eq(now.minus(ReturnAutoRefundService.PREFILTER)), isNull(), any(Integer.class)))
        .thenReturn(
            List.of(
                new ReturnRepository.Arrival(due, ARRIVED),
                // Arrived Tue 2 10:00 KST: due Sat 6, not yet.
                new ReturnRepository.Arrival(notDue, Instant.parse("2027-03-02T01:00:00Z"))));

    assertThat(service.duePage(now, null))
        .extracting(ReturnRepository.Arrival::id)
        .containsExactly(due);
  }
}
