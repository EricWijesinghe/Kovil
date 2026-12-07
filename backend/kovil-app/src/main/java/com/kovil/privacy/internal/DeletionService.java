package com.kovil.privacy.internal;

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
  private final Clock clock;

  public DeletionService(SubjectRepository subjects, RetentionRuleRepository rules, Clock clock) {
    this.subjects = subjects;
    this.rules = rules;
    this.clock = clock;
  }

  @Transactional
  public DeletionView request(long userId) {
    Instant now = clock.instant();
    Instant purgeAfter = RetentionPolicy.purgeAfter(now, rules.longestTransactionMonths());
    if (subjects.markDeleted(userId, now, purgeAfter) == 0) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.VALIDATION_FAILED, "Account already deleted");
    }
    return new DeletionView(now, purgeAfter);
  }
}
