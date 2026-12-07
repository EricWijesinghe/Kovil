package com.kovil.loyalty.internal;

import com.kovil.loyalty.api.LoyaltyDtos.CheckinView;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Daily check-in reward. The KST date is the idempotency key, so a second claim is a conflict. */
@Service
public class CheckinService {

  private final LoyaltyLedger ledger;
  private final LoyaltyQueryRepository queries;
  private final Clock clock;

  CheckinService(LoyaltyLedger ledger, LoyaltyQueryRepository queries, Clock clock) {
    this.ledger = ledger;
    this.queries = queries;
    this.clock = clock;
  }

  @Transactional
  public CheckinView checkIn(long userId) {
    String date = LoyaltyPolicy.checkinDateKey(clock.instant());
    if (!ledger.earn(userId, LoyaltyLedger.EARN_CHECKIN, date, LoyaltyPolicy.CHECKIN_REWARD)) {
      throw LoyaltyErrors.alreadyCheckedIn();
    }
    long balance = queries.account(userId).map(LoyaltyQueryRepository.Account::balance).orElse(0L);
    return new CheckinView(date, LoyaltyPolicy.CHECKIN_REWARD, balance);
  }
}
