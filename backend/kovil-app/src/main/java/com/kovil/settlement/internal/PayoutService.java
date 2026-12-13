package com.kovil.settlement.internal;

import static com.kovil.settlement.internal.SettlementErrors.INSUFFICIENT_BALANCE;
import static com.kovil.settlement.internal.SettlementErrors.PAYOUT_ACCOUNT_REQUIRED;
import static com.kovil.settlement.internal.SettlementErrors.PAYOUT_CAP_EXCEEDED;
import static com.kovil.settlement.internal.SettlementErrors.SELLER_NOT_APPROVED;

import com.kovil.settlement.api.SettlementDtos.PayoutView;
import com.kovil.settlement.internal.SellerDirectory.SellerRef;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Two-step payout: STAFF proposes (funds held at proposal), ADMIN approves (step-up above 5M KRW,
 * four-eyes, 24 h new-account hold). Dispatch happens after the approval commits.
 */
@Service
public class PayoutService {

  static final int LIST_LIMIT = 100;

  private final SellerDirectory sellers;
  private final PayoutRepository payouts;
  private final LedgerRepository ledger;
  private final LedgerPoster poster;
  private final PayoutAccountService accounts;
  private final PayoutDispatcher dispatcher;
  private final PayoutAudit audit;
  private final StepUpVerifier stepUp;
  private final PayoutAccountHold accountHold;
  private final TransactionTemplate tx;
  private final Clock clock;

  PayoutService(
      SellerDirectory sellers,
      PayoutRepository payouts,
      LedgerRepository ledger,
      LedgerPoster poster,
      PayoutAccountService accounts,
      PayoutDispatcher dispatcher,
      PayoutAudit audit,
      StepUpVerifier stepUp,
      PayoutAccountHold accountHold,
      TransactionTemplate tx,
      Clock clock) {
    this.sellers = sellers;
    this.payouts = payouts;
    this.ledger = ledger;
    this.poster = poster;
    this.accounts = accounts;
    this.dispatcher = dispatcher;
    this.audit = audit;
    this.stepUp = stepUp;
    this.accountHold = accountHold;
    this.tx = tx;
    this.clock = clock;
  }

  public PayoutView propose(Actor actor, UUID sellerPublicId, long amountKrw) {
    return tx.execute(
        status -> {
          SellerRef seller =
              sellers
                  .lockByPublicId(sellerPublicId)
                  .orElseThrow(() -> ProblemException.notFound("seller not found"));
          return proposeLocked(actor, seller, amountKrw, null).orElseThrow();
        });
  }

  /**
   * Weekly batch: proposes min(balance, remaining cap) per seller. Returns false when nothing is
   * due.
   */
  public boolean proposeForBatch(Actor actor, UUID batchId, long sellerUserId) {
    Boolean proposed =
        tx.execute(
            status ->
                sellers
                    .lockByUserId(sellerUserId)
                    .map(seller -> proposeLocked(actor, seller, null, batchId).isPresent())
                    .orElse(false));
    return Boolean.TRUE.equals(proposed);
  }

  private Optional<PayoutView> proposeLocked(
      Actor actor, SellerRef seller, Long requested, UUID batchId) {
    if (!"APPROVED".equals(seller.status())) {
      throw ProblemException.conflict(SELLER_NOT_APPROVED, "seller is not approved");
    }
    long userId = seller.userId();
    if (accounts.find(userId).isEmpty()) {
      throw ProblemException.conflict(PAYOUT_ACCOUNT_REQUIRED, "seller has no payout account");
    }
    long balance = ledger.payableKrw(userId);
    long used = payouts.sumProposedSince(userId, PayoutPolicy.monthStart(clock.instant()));
    long cap = PayoutPolicy.remainingCap(seller.payoutStatus(), used);
    long amount = requested != null ? requested : Math.min(balance, cap);
    if (requested == null && amount <= 0) {
      return Optional.empty();
    }
    if (amount > cap) {
      throw ProblemException.conflict(PAYOUT_CAP_EXCEEDED, "monthly payout cap exceeded");
    }
    if (amount > balance) {
      throw ProblemException.conflict(INSUFFICIENT_BALANCE, "amount exceeds seller balance");
    }
    return Optional.of(hold(actor, userId, amount, batchId));
  }

  private PayoutView hold(Actor actor, long userId, long amount, UUID batchId) {
    UUID id = Ids.newUuidV7();
    UUID journalId =
        poster
            .postOnce("payout_requested", id, LedgerJournals.payoutRequested(userId, amount))
            .orElseThrow();
    payouts.insert(id, userId, amount, actor.userId(), batchId, journalId);
    audit.record(actor.userId(), actor.highestRole().orElse(null), "payout.proposed", id);
    return PayoutViews.of(payouts.find(id).orElseThrow());
  }

  public PayoutView approve(Actor actor, UUID payoutId, String stepUpToken) {
    PayoutRow approved = tx.execute(status -> approveLocked(actor, payoutId, stepUpToken));
    return dispatcher.dispatch(approved);
  }

  private PayoutRow approveLocked(Actor actor, UUID payoutId, String stepUpToken) {
    PayoutRow row = lockProposed(payoutId);
    if (row.proposedBy() == actor.userId()) {
      throw ProblemException.forbidden("proposer cannot approve their own payout");
    }
    Instant now = clock.instant();
    PayoutAccountRepository.AccountRow account =
        accounts
            .row(row.sellerId())
            .orElseThrow(
                () -> ProblemException.conflict(PAYOUT_ACCOUNT_REQUIRED, "no payout account"));
    if (!accountHold.elapsed(account.setAt(), now)) {
      throw ProblemException.conflict(
          ProblemException.COOLDOWN_ACTIVE, "payout account is within its 24 h hold");
    }
    if (PayoutPolicy.requiresStepUp(row.amountKrw()) && !stepUp.consume(actor, stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED,
          ProblemException.STEP_UP_REQUIRED,
          "step-up required for payouts above 5M KRW");
    }
    payouts.setDecision(payoutId, "APPROVED", actor.userId(), now);
    audit.record(actor.userId(), actor.highestRole().orElse(null), "payout.approved", payoutId);
    return payouts.find(payoutId).orElseThrow();
  }

  public PayoutView reject(Actor actor, UUID payoutId) {
    return tx.execute(
        status -> {
          PayoutRow row = lockProposed(payoutId);
          payouts.setDecision(payoutId, "REJECTED", null, clock.instant());
          poster.postOnce(
              "payout_reversed",
              payoutId,
              LedgerJournals.payoutReversed(row.sellerId(), row.amountKrw()));
          audit.record(
              actor.userId(), actor.highestRole().orElse(null), "payout.rejected", payoutId);
          return PayoutViews.of(payouts.find(payoutId).orElseThrow());
        });
  }

  public List<PayoutView> listForSeller(long userId) {
    return payouts.listForSeller(userId, LIST_LIMIT).stream().map(PayoutViews::of).toList();
  }

  public List<PayoutView> listByStatus(String status) {
    return payouts.listByStatus(status, LIST_LIMIT).stream().map(PayoutViews::of).toList();
  }

  private PayoutRow lockProposed(UUID payoutId) {
    PayoutRow row =
        payouts.lock(payoutId).orElseThrow(() -> ProblemException.notFound("payout not found"));
    if (!"PROPOSED".equals(row.status())) {
      throw new ProblemException(
          HttpStatus.CONFLICT, ProblemException.ILLEGAL_TRANSITION, "payout is " + row.status());
    }
    return row;
  }
}
