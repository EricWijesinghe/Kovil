package com.kovil.loyalty.internal;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Captures paid orders and earns points on purchase confirmation at the buyer's tier rate. */
@Service
class OrderPointsService {

  private static final Logger LOG = LoggerFactory.getLogger(OrderPointsService.class);

  private final LoyaltyLedger ledger;
  private final LoyaltyQueryRepository queries;
  private final Clock clock;

  OrderPointsService(LoyaltyLedger ledger, LoyaltyQueryRepository queries, Clock clock) {
    this.ledger = ledger;
    this.queries = queries;
    this.clock = clock;
  }

  void recordPayment(UUID orderId, long buyerId, long amountKrw) {
    queries.insertOrderFact(orderId, buyerId, amountKrw, clock.instant());
  }

  /**
   * Earns once per order at the first seller-order confirmation, on the amount still owed to the
   * buyer. Lines returned or cancelled before confirmation earn nothing (ADR-MRP-1 residual).
   */
  @Transactional
  public void earnForOrder(UUID orderId) {
    Optional<LoyaltyQueryRepository.OrderFact> fact = queries.orderFact(orderId);
    if (fact.isEmpty()) {
      LOG.warn("no payment fact for order {}, no points earned", orderId);
      return;
    }
    long buyerId = fact.get().buyerId();
    Tier tier = queries.account(buyerId).map(a -> Tier.named(a.tier())).orElse(Tier.BRONZE);
    long eligible = queries.eligibleAmount(orderId, fact.get().amountKrw());
    long points = tier.earnFor(eligible);
    if (points > 0) {
      ledger.earn(buyerId, LoyaltyLedger.EARN_PURCHASE, "order:" + orderId, points);
    }
  }
}
