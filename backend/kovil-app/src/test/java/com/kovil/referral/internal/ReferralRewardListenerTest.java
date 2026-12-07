package com.kovil.referral.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.referral.api.ReferralEvents.ReferralRewarded;
import com.kovil.referral.internal.ReferralRepository.AttributedOrder;
import com.kovil.shipping.api.PurchaseConfirmed;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ReferralRewardListenerTest {

  private static final UUID ORDER = UUID.randomUUID();
  private final ReferralRepository repository = mock(ReferralRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final ReferralRewardListener listener = new ReferralRewardListener(repository, events);

  @Test
  void belowThresholdOrderPaysNothing() {
    when(repository.findAttributedForOrder(ORDER))
        .thenReturn(Optional.of(new AttributedOrder(9L, 1L, 2L, 19_999L)));

    listener.onConfirmed(new PurchaseConfirmed(ORDER, UUID.randomUUID(), Instant.now()));

    verify(repository, never()).lockReferrer(anyLong());
    verify(events, never()).publishEvent(any());
  }

  @Test
  void qualifyingFirstOrderPaysBothSidesOnce() {
    when(repository.findAttributedForOrder(ORDER))
        .thenReturn(Optional.of(new AttributedOrder(9L, 1L, 2L, 20_000L)));
    when(repository.rewardedPointsSince(anyLong(), any())).thenReturn(0L);
    when(repository.markRewarded(anyLong(), anyLong(), anyLong(), any())).thenReturn(1);

    listener.onConfirmed(new PurchaseConfirmed(ORDER, UUID.randomUUID(), Instant.now()));

    verify(events).publishEvent(new ReferralRewarded(1L, 2L, 3_000L, 3_000L));
  }

  @Test
  void alreadyRewardedReferralPaysNothingAgain() {
    when(repository.findAttributedForOrder(ORDER))
        .thenReturn(Optional.of(new AttributedOrder(9L, 1L, 2L, 50_000L)));
    when(repository.rewardedPointsSince(anyLong(), any())).thenReturn(0L);
    when(repository.markRewarded(anyLong(), anyLong(), anyLong(), any())).thenReturn(0);

    listener.onConfirmed(new PurchaseConfirmed(ORDER, UUID.randomUUID(), Instant.now()));

    verify(events, never()).publishEvent(any());
  }
}
