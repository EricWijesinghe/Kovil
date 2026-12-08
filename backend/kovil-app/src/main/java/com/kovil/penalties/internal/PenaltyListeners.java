package com.kovil.penalties.internal;

import com.kovil.penalties.api.PenaltyApi;
import com.kovil.penalties.api.PenaltyInbound;
import com.kovil.penalties.api.PenaltyKind;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Turns chat and order events into warnings. The deadline itself is decided in chat. */
@Component
class PenaltyListeners {

  private final PenaltyApi penalties;

  PenaltyListeners(PenaltyApi penalties) {
    this.penalties = penalties;
  }

  @EventListener
  void onResponseDelay(PenaltyInbound.ResponseDelayBreached event) {
    penalties.recordWarning(
        event.sellerId(), PenaltyKind.RESPONSE_DELAY, event.threadRef(), event.breachedAt());
  }

  @EventListener
  void onSoldOutCancelled(PenaltyInbound.SoldOutCancelled event) {
    penalties.recordWarning(
        event.sellerId(), PenaltyKind.SOLD_OUT_RATE, event.sellerOrderRef(), event.cancelledAt());
  }
}
