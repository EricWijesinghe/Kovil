package com.kovil.privacy.internal;

import com.kovil.privacy.api.DeletionBlockersView;
import com.kovil.privacy.api.PrivacyDtos.DeletionView;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Account deletion. Login stops at once (soft delete). PII is cleared after the longest
 * transactional retention period, because orders and payments must be kept for their statutory
 * term.
 */
@Service
public class DeletionService {

  // shortcut: one 60-month window for every subject; refine per subject (no orders = shorter
  // window)
  // once order and dispute tables are joined, and get counsel sign-off before launch.
  private final SubjectRepository subjects;
  private final RetentionRuleRepository rules;
  private final DeletionBlockerRepository blockers;
  private final Clock clock;

  public DeletionService(
      SubjectRepository subjects,
      RetentionRuleRepository rules,
      DeletionBlockerRepository blockers,
      Clock clock) {
    this.subjects = subjects;
    this.rules = rules;
    this.blockers = blockers;
    this.clock = clock;
  }

  /** Read-only pre-check so the app can explain a block before the buyer re-verifies. */
  @Transactional(readOnly = true)
  public DeletionBlockersView blockers(long userId) {
    return blockers.load(userId);
  }

  @Transactional
  public DeletionView request(long userId, String reason) {
    if (blockers.load(userId).blocked()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.WITHDRAWAL_BLOCKED,
          "Open orders or return claims must finish before the account can be deleted");
    }
    Instant now = clock.instant();
    Instant purgeAfter = RetentionPolicy.purgeAfter(now, rules.longestTransactionMonths());
    if (subjects.markDeleted(userId, now, purgeAfter, reason) == 0) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.WITHDRAWAL_ALREADY_REQUESTED, "Account already deleted");
    }
    return new DeletionView(now, purgeAfter);
  }
}
