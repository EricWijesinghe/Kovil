package com.kovil.priceprotect.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.priceprotect.api.PriceProtectionEvents;
import com.kovil.settlement.api.SettlementInbound;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/**
 * A return takes back the credit on the seller order; both the points and the ledger legs follow.
 */
class PriceProtectionReversalListenerTest {

  @Test
  void returnReversesEachClaimOnTheSellerOrder() {
    PriceProtectionRepository repo = mock(PriceProtectionRepository.class);
    ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    UUID sellerOrder = UUID.randomUUID();
    UUID claim = UUID.randomUUID();
    when(repo.reverseClaims(sellerOrder, null))
        .thenReturn(List.of(new PriceProtectionRepository.Claim(claim, 7L, 3_000L)));

    new PriceProtectionReversalListener(repo, events)
        .onSellerOrderRefunded(
            new SettlementInbound.SellerOrderRefunded(UUID.randomUUID(), sellerOrder, 40_000L));

    verify(events).publishEvent(new PriceProtectionEvents.Reversed(claim, 7L, 3_000L));
    verify(events).publishEvent(new SettlementInbound.MarketingExpenseReversed(claim, 3_000L));
  }

  @Test
  void cancelReversesClaimsOfTheWholeOrder() {
    PriceProtectionRepository repo = mock(PriceProtectionRepository.class);
    ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    UUID order = UUID.randomUUID();
    when(repo.reverseClaims(isNull(), any())).thenReturn(List.of());

    new PriceProtectionReversalListener(repo, events)
        .onOrderCancelled(
            new com.kovil.order.api.OrderEvents.OrderCancelled(order, 7L, "BUYER_CANCEL"));

    verify(repo).reverseClaims(null, order);
  }
}
