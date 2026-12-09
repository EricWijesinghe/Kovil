package com.kovil.chat.internal;

import com.kovil.returns.api.ReturnHelpRequested;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Puts a buyer's "Get help from Kovil" claim thread into the admin escalation queue (C-58). */
@Component
class ClaimHelpListener {

  private final ReplyDeadlineService service;

  ClaimHelpListener(ReplyDeadlineService service) {
    this.service = service;
  }

  @EventListener
  void onHelpRequested(ReturnHelpRequested event) {
    service.escalateClaimHelp(event.buyerId(), event.sellerId(), event.requestedAt());
  }
}
