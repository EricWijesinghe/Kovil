package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderStatusApi;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnRefundRequested;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;

/** The one refund path behind inspection pass and the 3-business-day auto refund. */
class ReturnRefunderTest {

  private static final Instant NOW = Instant.parse("2027-03-05T00:00:00Z");
  private static final UUID ID = UUID.randomUUID();

  private final ReturnRepository repo = mock(ReturnRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final TimeDealApi timeDeals = mock(TimeDealApi.class);
  private final ReturnQuoteService quotes = mock(ReturnQuoteService.class);
  private final OrderStatusApi orders = mock(OrderStatusApi.class);
  private final ReturnRefunder refunder =
      new ReturnRefunder(
          repo,
          events,
          timeDeals,
          quotes,
          mock(FieldCipher.class),
          orders,
          Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void refundPublishesTheEventCompletesTheRowThenRollsUpTheOrder() {
    ReturnRow row = ReturnTestRows.row(ID, ReturnKind.RETURN, ReturnStatus.RECEIVED, NOW);
    when(quotes.settle(any(), any(), any(), any(Integer.class), any(Long.class)))
        .thenReturn(
            new ReturnQuoteService.Settled(
                new RefundCalculator.Step(30_000L, 30_000L, 0L, 0L, 0L, 0L, List.of()), true));
    when(repo.lineFact(ReturnTestRows.LINE)).thenReturn(new ReturnRepository.LineFact(5L, 1));

    long refund = refunder.refund(row, "note");

    assertThat(refund).isEqualTo(30_000L);
    ArgumentCaptor<ReturnRefundRequested> event =
        ArgumentCaptor.forClass(ReturnRefundRequested.class);
    InOrder order = inOrder(orders, events, repo);
    order.verify(orders).lockForReturn(ReturnTestRows.ORDER);
    order.verify(events).publishEvent(event.capture());
    order
        .verify(repo)
        .update(
            ID, new ReturnUpdate(ReturnStatus.COMPLETED, null, null, null, "note", 30_000L, null));
    order.verify(orders).syncAfterReturn(ReturnTestRows.ORDER, ReturnTestRows.SELLER_ORDER);
    assertThat(event.getValue().grossKrw()).isEqualTo(30_000L);
    assertThat(event.getValue().sellerOrderId()).isEqualTo(ReturnTestRows.SELLER_ORDER);
    verify(timeDeals).releaseLine(ReturnTestRows.ORDER, 5L);
  }

  @Test
  void partialLineReturnReleasesOnlyTheReturnedQty() {
    ReturnRow row = ReturnTestRows.row(ID, ReturnKind.RETURN, ReturnStatus.RECEIVED, NOW);
    when(quotes.settle(any(), any(), any(), any(Integer.class), any(Long.class)))
        .thenReturn(
            new ReturnQuoteService.Settled(
                new RefundCalculator.Step(10_000L, 10_000L, 0L, 0L, 0L, 0L, List.of()), false));
    when(repo.lineFact(ReturnTestRows.LINE)).thenReturn(new ReturnRepository.LineFact(5L, 3));

    refunder.refund(row, null);

    verify(timeDeals).releaseQty(eq(ReturnTestRows.ORDER), eq(5L), eq(1));
  }
}
