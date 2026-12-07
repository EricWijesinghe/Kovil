package com.kovil.loyalty.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Points are earned only on the part of the order not returned or cancelled before confirmation.
 */
class OrderPointsEligibilityTest {

  @Test
  void earnsOnTheEligibleAmountNotTheWholeOrder() {
    UUID order = UUID.randomUUID();
    LoyaltyLedger ledger = mock(LoyaltyLedger.class);
    LoyaltyQueryRepository queries = mock(LoyaltyQueryRepository.class);
    when(queries.orderFact(order))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.OrderFact(7L, 100_000L)));
    when(queries.eligibleAmount(order, 100_000L)).thenReturn(60_000L);

    new OrderPointsService(ledger, queries, Clock.systemUTC()).earnForOrder(order);

    verify(ledger)
        .earn(
            eq(7L),
            eq(LoyaltyLedger.EARN_PURCHASE),
            eq("order:" + order),
            eq(Tier.BRONZE.earnFor(60_000L)));
  }

  @Test
  void fullyReturnedOrderEarnsNothing() {
    UUID order = UUID.randomUUID();
    LoyaltyLedger ledger = mock(LoyaltyLedger.class);
    LoyaltyQueryRepository queries = mock(LoyaltyQueryRepository.class);
    when(queries.orderFact(order))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.OrderFact(7L, 100_000L)));
    when(queries.eligibleAmount(order, 100_000L)).thenReturn(0L);

    new OrderPointsService(ledger, queries, Clock.systemUTC()).earnForOrder(order);

    verify(ledger, org.mockito.Mockito.never()).earn(anyLong(), any(), any(), anyLong());
  }
}
