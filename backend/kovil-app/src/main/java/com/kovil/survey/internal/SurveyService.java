package com.kovil.survey.internal;

import com.kovil.promo.api.PromoApi;
import com.kovil.survey.api.SurveyDtos.StyleSurveyRequest;
import com.kovil.survey.api.SurveyDtos.StyleSurveyStatus;
import com.kovil.survey.api.SurveyDtos.SubmitResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores the member's style answers. The first completion issues the welcome coupon in the same
 * transaction, so the coupon is issued exactly once and rolls back with a failed submit.
 */
@Service
public class SurveyService {

  private final SurveyRepository repository;
  private final PromoApi promo;

  public SurveyService(SurveyRepository repository, PromoApi promo) {
    this.repository = repository;
    this.promo = promo;
  }

  @Transactional
  public SubmitResult submit(long userId, StyleSurveyRequest request) {
    var answers = StyleSurveyRules.validate(request);
    boolean first = repository.upsert(userId, answers);
    if (first) {
      promo.issueStyleSurveyCoupon(userId);
    }
    return new SubmitResult(first);
  }

  /** Records a skip. Idempotent; a later submit still completes the survey normally. */
  @Transactional
  public void skip(long userId) {
    repository.recordSkip(userId);
  }

  @Transactional(readOnly = true)
  public StyleSurveyStatus status(long userId) {
    boolean skipped = repository.isSkipped(userId);
    return repository
        .find(userId)
        .map(answers -> new StyleSurveyStatus(true, answers, skipped))
        .orElseGet(() -> new StyleSurveyStatus(false, null, skipped));
  }
}
