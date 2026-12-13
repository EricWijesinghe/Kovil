package com.kovil.benefits.internal;

import static com.kovil.benefits.internal.BenefitsMath.commissionFromLedger;
import static com.kovil.benefits.internal.BenefitsMath.translationCostKrw;

import com.kovil.benefits.api.BenefitsSummary;
import com.kovil.system.SettingsService;
import com.kovil.system.api.BenefitKeys;
import com.kovil.translation.api.TranslationUsageApi;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Assembles the current Seoul month's benefit cost and commission revenue. */
@Service
public class BenefitsSummaryService {

  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  private final BenefitsRepository repo;
  private final TranslationUsageApi translationUsage;
  private final SettingsService settings;
  private final Clock clock;

  public BenefitsSummaryService(
      BenefitsRepository repo,
      TranslationUsageApi translationUsage,
      SettingsService settings,
      Clock clock) {
    this.repo = repo;
    this.translationUsage = translationUsage;
    this.settings = settings;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public BenefitsSummary thisMonth() {
    YearMonth month = YearMonth.now(clock.withZone(SEOUL));
    Instant from = month.atDay(1).atStartOfDay(SEOUL).toInstant();
    Instant to = month.plusMonths(1).atDay(1).atStartOfDay(SEOUL).toInstant();
    long chars = translationUsage.charsSent(month);
    long unitPrice = settings.resolveLong(BenefitKeys.TRANSLATION_UNIT_PRICE);
    return new BenefitsSummary(
        month.toString(),
        repo.couponCostKrw(from, to),
        repo.pointsCost(from, to),
        commissionFromLedger(repo.commissionSignedSumKrw(from, to)),
        chars,
        unitPrice,
        translationCostKrw(chars, unitPrice));
  }
}
