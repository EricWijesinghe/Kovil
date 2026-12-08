package com.kovil.payment.internal;

import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.internal.PaymentRepository.Intent;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Re-fetches state from Toss before changing anything (03 §10.7). Used by webhooks and the fail
 * redirect. The webhook body alone never moves money state.
 */
@Service
public class PaymentReconciler {

  private final PaymentRepository repository;
  private final PaymentTransitions transitions;
  private final PaymentGateway gateway;

  PaymentReconciler(
      PaymentRepository repository, PaymentTransitions transitions, PaymentGateway gateway) {
    this.repository = repository;
    this.transitions = transitions;
    this.gateway = gateway;
  }

  public void syncByPaymentKey(String paymentKey) {
    GatewayPayment pg = gateway.fetchByPaymentKey(paymentKey);
    repository.findIntentByOrder(pg.orderId()).ifPresent(i -> transitions.apply(i, pg));
  }

  /**
   * Deposit sweep for a waiting account. A missing PG payment never fails it; expiry does.
   */
  public void syncWaitingDeposit(UUID orderId) {
    Optional<Intent> intent = repository.findIntentByOrder(orderId);
    Optional<GatewayPayment> pg = gateway.fetchByOrderId(orderId);
    if (intent.isPresent() && pg.isPresent()) {
      transitions.apply(intent.get(), pg.get());
    }
  }

  /** Fail redirect: if Toss has no approved payment for the order, the attempt failed. */
  public void reconcileOrder(UUID orderId, String redirectCode) {
    Optional<Intent> intent = repository.findIntentByOrder(orderId);
    if (intent.isEmpty() || !isOpen(intent.get())) {
      return;
    }
    Optional<GatewayPayment> pg = gateway.fetchByOrderId(orderId);
    if (pg.isPresent()) {
      transitions.apply(intent.get(), pg.get());
    } else {
      transitions.markFailed(intent.get(), redirectCode);
    }
  }

  private static boolean isOpen(Intent intent) {
    return "CREATED".equals(intent.state()) || "CONFIRMING".equals(intent.state());
  }
}
