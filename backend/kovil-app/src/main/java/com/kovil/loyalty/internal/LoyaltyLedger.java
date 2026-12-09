package com.kovil.loyalty.internal;

import com.kovil.shared.id.Ids;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Posts points movements. Every method is one transaction: journal, double-entry legs, lots and the
 * balance cache move together or not at all. Replays of the same (kind, sourceKey) post nothing.
 */
@Service
public class LoyaltyLedger {

  static final String EARN_PURCHASE = "EARN_PURCHASE";
  static final String EARN_CHECKIN = "EARN_CHECKIN";
  static final String EARN_REFERRAL = "EARN_REFERRAL";
  static final String EARN_PRICE_PROTECTION = "EARN_PRICE_PROTECTION";
  static final String EARN_REVIEW = "EARN_REVIEW";
  static final String EARN_OOTD = "EARN_OOTD";
  static final String EARN_COMMENT = "EARN_COMMENT";
  static final String EARN_ADMIN = "EARN_ADMIN";
  static final String SPEND_CHECKOUT = "SPEND_CHECKOUT";
  static final String EXPIRE = "EXPIRE";
  static final String REVERSE_EARN = "REVERSE_EARN";
  static final String RESTORE_SPEND = "RESTORE_SPEND";

  private final LoyaltyLedgerRepository repo;
  private final Clock clock;

  LoyaltyLedger(LoyaltyLedgerRepository repo, Clock clock) {
    this.repo = repo;
    this.clock = clock;
  }

  /**
   * Credits points with a 12-month lot. Returns false when this (kind, sourceKey) already posted.
   */
  @Transactional
  public boolean earn(long userId, String kind, String sourceKey, long points) {
    UUID journal = Ids.newUuidV7();
    if (!repo.insertJournal(journal, userId, kind, sourceKey, points)) {
      return false;
    }
    credit(userId, journal, points);
    return true;
  }

  /**
   * Claws back earned points. What the open lots cannot cover becomes owed, which blocks spend
   * until later credits repay it. Returns false on replay.
   */
  @Transactional
  public boolean reverseEarned(long userId, String sourceKey, long points) {
    UUID journal = Ids.newUuidV7();
    if (!repo.insertJournal(journal, userId, REVERSE_EARN, sourceKey, points)) {
      return false;
    }
    repo.lockBalance(userId);
    long drawn = drawAvailable(userId, points);
    if (drawn > 0) {
      repo.insertEntries(journal, -drawn);
      repo.addDebit(userId, drawn);
    }
    if (points > drawn) {
      repo.addOwed(userId, points - drawn);
    }
    return true;
  }

  /** Gives back points a cancelled or returned line had spent. Repays owed first. */
  @Transactional
  public boolean restoreSpent(long userId, String sourceKey, long points) {
    UUID journal = Ids.newUuidV7();
    if (!repo.insertJournal(journal, userId, RESTORE_SPEND, sourceKey, points)) {
      return false;
    }
    credit(userId, journal, points);
    return true;
  }

  /**
   * Books points into the balance after repaying any owed clawback; only the rest becomes a lot.
   */
  private void credit(long userId, UUID journal, long points) {
    long repay = Math.min(repo.lockOwed(userId), points);
    if (repay > 0) {
      repo.addOwed(userId, -repay);
    }
    long credit = points - repay;
    if (credit > 0) {
      repo.insertEntries(journal, credit);
      repo.insertLot(
          Ids.newUuidV7(),
          userId,
          journal,
          credit,
          expiry(clock.instant(), repo.policy().validityMonths()));
      repo.addCredit(userId, credit);
    }
  }

  /** Takes up to points from open lots, oldest first. Returns how much was taken. */
  private long drawAvailable(long userId, long points) {
    long need = points;
    for (LoyaltyLedgerRepository.Lot lot : repo.lockOpenLots(userId, clock.instant())) {
      long take = Math.min(lot.remaining(), need);
      repo.setRemaining(lot.id(), lot.remaining() - take);
      need -= take;
      if (need == 0) {
        break;
      }
    }
    return points - need;
  }

  /** Debits points oldest lot first. Returns false on replay; throws when the balance is short. */
  @Transactional
  public boolean spend(long userId, String sourceKey, long points) {
    UUID journal = Ids.newUuidV7();
    if (!repo.insertJournal(journal, userId, SPEND_CHECKOUT, sourceKey, points)) {
      return false;
    }
    expireDue(userId);
    if (repo.lockBalance(userId) < points) {
      throw LoyaltyErrors.insufficient();
    }
    drawFifo(userId, points);
    repo.insertEntries(journal, -points);
    repo.addDebit(userId, points);
    return true;
  }

  /** Expires every due lot of one user. Locks the account first, the same order spend uses. */
  @Transactional
  public void expireDue(long userId) {
    Instant now = clock.instant();
    repo.lockBalance(userId);
    for (LoyaltyLedgerRepository.Lot lot : repo.lockExpiredLots(userId, now)) {
      UUID journal = Ids.newUuidV7();
      if (!repo.insertJournal(journal, userId, EXPIRE, lot.id().toString(), lot.remaining())) {
        throw new IllegalStateException("expiry replayed for lot " + lot.id());
      }
      repo.insertEntries(journal, -lot.remaining());
      repo.setRemaining(lot.id(), 0L);
      repo.addDebit(userId, lot.remaining());
    }
  }

  private void drawFifo(long userId, long points) {
    long need = points;
    for (LoyaltyLedgerRepository.Lot lot : repo.lockOpenLots(userId, clock.instant())) {
      long take = Math.min(lot.remaining(), need);
      repo.setRemaining(lot.id(), lot.remaining() - take);
      need -= take;
      if (need == 0) {
        return;
      }
    }
    // Unreachable while the balance cache equals the open lots; roll back rather than overdraw.
    throw new IllegalStateException("points lots short of balance for user " + userId);
  }

  static Instant expiry(Instant earnedAt) {
    return expiry(earnedAt, LoyaltyPolicy.EXPIRY_MONTHS);
  }

  static Instant expiry(Instant earnedAt, int months) {
    return earnedAt.atZone(ZoneOffset.UTC).plusMonths(months).toInstant();
  }
}
