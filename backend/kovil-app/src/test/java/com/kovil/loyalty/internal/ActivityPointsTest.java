package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.system.BenefitKeys;
import com.kovil.system.SettingsService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ActivityPointsTest {

  private static final UUID ORDER = UUID.randomUUID();
  private static final long PRODUCT = 9L;
  private static final long USER = 7L;
  private static final Instant EARNED_AT = Instant.parse("2026-01-01T00:00:00Z");

  private final LoyaltyLedger ledger = mock(LoyaltyLedger.class);
  private final LoyaltyLedgerRepository repo = mock(LoyaltyLedgerRepository.class);
  private final LoyaltyQueryRepository queries = mock(LoyaltyQueryRepository.class);
  private final LoyaltyPointsProperties props =
      new LoyaltyPointsProperties(false, null, null, null, null, null, null);
  private final SettingsService settings = policy();

  private static SettingsService policy() {
    SettingsService s = mock(SettingsService.class);
    when(s.resolveLong(BenefitKeys.POINTS_RATE)).thenReturn(5L);
    when(s.resolveLong(BenefitKeys.POINTS_MAX)).thenReturn(1_000L);
    when(s.resolveLong(BenefitKeys.POINTS_TEXT_ONLY_BELOW)).thenReturn(10_000L);
    return s;
  }

  private ActivityPoints activity(Clock clock) {
    return new ActivityPoints(ledger, repo, queries, props, settings, clock);
  }

  private void paidOrder(long amountKrw) {
    when(queries.orderFact(ORDER))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.OrderFact(USER, amountKrw)));
  }

  @Test
  void reviewPointsAreRateOfPaidAmountCappedAtMax() {
    paidOrder(50_000L);
    ActivityPoints points = activity(Clock.systemUTC());

    assertThat(points.reviewPoints(ORDER, false, 20)).isEqualTo(1_000L);
    paidOrder(12_000L);
    assertThat(points.reviewPoints(ORDER, false, 20)).isEqualTo(600L);
  }

  @Test
  void textReviewNeedsTwentyChars() {
    paidOrder(20_000L);
    ActivityPoints points = activity(Clock.systemUTC());

    assertThat(points.reviewPoints(ORDER, false, 20)).isEqualTo(1_000L);
    assertThat(points.reviewPoints(ORDER, false, 19)).isZero();
  }

  @Test
  void photoReviewsEarnOnlyFromTheTextOnlyThreshold() {
    ActivityPoints points = activity(Clock.systemUTC());

    paidOrder(9_999L);
    assertThat(points.reviewPoints(ORDER, true, 0)).isZero();
    paidOrder(10_000L);
    assertThat(points.reviewPoints(ORDER, true, 0)).isEqualTo(500L);
  }

  @Test
  void reviewWithoutOrderFactEarnsNothing() {
    assertThat(activity(Clock.systemUTC()).reviewPoints(ORDER, true, 0)).isZero();
  }

  @Test
  void reviewEarnKeyedByOrderItemSoAReplayPostsNothing() {
    when(ledger.earn(anyLong(), any(), any(), anyLong())).thenReturn(false);

    paidOrder(20_000L);
    boolean granted = activity(Clock.systemUTC()).earnReview(USER, ORDER, PRODUCT, false, 30);

    assertThat(granted).isFalse();
    verify(ledger)
        .earn(
            eq(USER),
            eq(LoyaltyLedger.EARN_REVIEW),
            eq("review:" + ORDER + ":" + PRODUCT),
            eq(1_000L));
  }

  @Test
  void reclaimAtExactlyThirtyDaysIsAllowed() {
    Instant deletedAt = EARNED_AT.plus(Duration.ofDays(30));
    when(queries.earnedJournal(USER, LoyaltyLedger.EARN_REVIEW, key()))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.EarnedJournal(500L, EARNED_AT)));
    when(ledger.reverseEarned(anyLong(), any(), anyLong())).thenReturn(true);

    boolean reclaimed = activity(Clock.systemUTC()).reclaimReview(USER, ORDER, PRODUCT, deletedAt);

    assertThat(reclaimed).isTrue();
    verify(ledger).reverseEarned(USER, "reclaim:" + key(), 500L);
  }

  @Test
  void reclaimAfterThirtyDaysKeepsThePoints() {
    Instant deletedAt = EARNED_AT.plus(Duration.ofDays(30)).plusSeconds(1);
    when(queries.earnedJournal(USER, LoyaltyLedger.EARN_REVIEW, key()))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.EarnedJournal(500L, EARNED_AT)));

    boolean reclaimed = activity(Clock.systemUTC()).reclaimReview(USER, ORDER, PRODUCT, deletedAt);

    assertThat(reclaimed).isFalse();
    verify(ledger, never()).reverseEarned(anyLong(), any(), anyLong());
  }

  @Test
  void reclaimWithoutAnEarnDoesNothing() {
    when(queries.earnedJournal(USER, LoyaltyLedger.EARN_REVIEW, key()))
        .thenReturn(Optional.empty());

    assertThat(activity(Clock.systemUTC()).reclaimReview(USER, ORDER, PRODUCT, EARNED_AT))
        .isFalse();
    verify(ledger, never()).reverseEarned(anyLong(), any(), anyLong());
  }

  @Test
  void commentStopsAtTheDailyCap() {
    Clock clock = Clock.fixed(Instant.parse("2026-01-01T03:00:00Z"), java.time.ZoneOffset.UTC);
    when(queries.journalCountSince(eq(USER), eq(LoyaltyLedger.EARN_COMMENT), any()))
        .thenReturn(10L);

    assertThat(activity(clock).earnComment(USER, 55L)).isFalse();
    verify(ledger, never()).earn(anyLong(), any(), any(), anyLong());
  }

  @Test
  void commentUnderTheCapEarnsTenPoints() {
    Clock clock = Clock.fixed(Instant.parse("2026-01-01T03:00:00Z"), java.time.ZoneOffset.UTC);
    when(queries.journalCountSince(eq(USER), eq(LoyaltyLedger.EARN_COMMENT), any())).thenReturn(9L);
    when(ledger.earn(eq(USER), eq(LoyaltyLedger.EARN_COMMENT), eq("comment:55"), eq(10L)))
        .thenReturn(true);

    assertThat(activity(clock).earnComment(USER, 55L)).isTrue();
    verify(repo).lockActivity(USER);
  }

  private String key() {
    return "review:" + ORDER + ":" + PRODUCT;
  }

  @Test
  void deletedOotdWithinThirtyDaysGivesItsPointsBack() {
    UUID post = UUID.randomUUID();
    when(queries.earnedJournal(USER, LoyaltyLedger.EARN_OOTD, "ootd:" + post))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.EarnedJournal(1_000L, EARNED_AT)));
    when(ledger.reverseEarned(anyLong(), any(), anyLong())).thenReturn(true);

    boolean reclaimed =
        activity(Clock.systemUTC()).reclaimOotd(USER, post, EARNED_AT.plus(Duration.ofDays(12)));

    assertThat(reclaimed).isTrue();
    verify(ledger).reverseEarned(USER, "reclaim:ootd:" + post, 1_000L);
  }

  @Test
  void deletedOotdAfterThirtyDaysKeepsThePoints() {
    UUID post = UUID.randomUUID();
    when(queries.earnedJournal(USER, LoyaltyLedger.EARN_OOTD, "ootd:" + post))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.EarnedJournal(1_000L, EARNED_AT)));

    boolean reclaimed =
        activity(Clock.systemUTC()).reclaimOotd(USER, post, EARNED_AT.plus(Duration.ofDays(31)));

    assertThat(reclaimed).isFalse();
    verify(ledger, never()).reverseEarned(anyLong(), any(), anyLong());
  }
}
