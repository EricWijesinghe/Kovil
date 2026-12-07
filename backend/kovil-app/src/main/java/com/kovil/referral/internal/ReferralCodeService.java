package com.kovil.referral.internal;

import com.kovil.referral.api.ReferralDtos.SummaryView;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Lazily creates the caller's share code and reports rewarded referrals. */
@Service
public class ReferralCodeService {

  private static final String SIGNUP_PATH = "/signup?ref=";

  private final ReferralRepository repository;

  public ReferralCodeService(ReferralRepository repository) {
    this.repository = repository;
  }

  public SummaryView summary(long userId) {
    String code = codeFor(userId);
    ReferralRepository.Tally tally = repository.tally(userId);
    return new SummaryView(code, SIGNUP_PATH + code, tally.rewardedCount(), tally.points());
  }

  /**
   * ON CONFLICT DO NOTHING absorbs both user and code collisions; retry a bounded number of times.
   */
  String codeFor(long userId) {
    for (int attempt = 0; attempt < ReferralRules.CODE_GENERATION_ATTEMPTS; attempt++) {
      Optional<String> existing = repository.findCode(userId);
      if (existing.isPresent()) {
        return existing.get();
      }
      repository.insertCodeIfAbsent(userId, ReferralCodes.generate());
    }
    return repository
        .findCode(userId)
        .orElseThrow(() -> new IllegalStateException("referral code could not be generated"));
  }
}
