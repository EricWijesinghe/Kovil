package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.system.api.BenefitKeys;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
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
  private final PointsPolicyStore policy = mock(PointsPolicyStore.class);

  private ActivityPoints activity(Clock clock) {
    when(policy.current()).thenReturn(PointsPolicyTest.DEFAULTS);
    Map<String, Long> settings =
        Map.of(
            BenefitKeys.POINTS_RATE, 5L,
            BenefitKeys.POINTS_MAX, 1_000L,
            BenefitKeys.POINTS_TEXT_ONLY_BELOW, 10_000L,
            BenefitKeys.POINTS_MIN_CHARS, 20L);
    return new ActivityPoints(ledger, repo, queries, policy, settings::get, clock);
  }

  @Test
  void reviewEarnsFivePercentOfPaidCappedAndTextNeedsTwentyChars() {
    when(ledger.earn(anyLong(), any(), any(), anyLong())).thenReturn(true);
    ActivityPoints points = activity(Clock.systemUTC());

    assertThat(points.earnReview(earn(false, 19, 30_000))).isFalse();
    assertThat(points.earnReview(earn(false, 20, 30_000))).isTrue();

    verify(ledger).earn(eq(USER), eq(LoyaltyLedger.EARN_REVIEW), anyString(), eq(1_000L));
  }

  @Test
  void reviewEarnKeyedByOrderItemSoAReplayPostsNothing() {
    when(ledger.earn(anyLong(), any(), any(), anyLong())).thenReturn(false);

    boolean granted = activity(Clock.systemUTC()).earnReview(earn(false, 30, 2_000));

    assertThat(granted).isFalse();
    verify(ledger)
        .earn(
            eq(USER),
            eq(LoyaltyLedger.EARN_REVIEW),
            eq("review:" + ORDER + ":" + PRODUCT),
            eq(100L));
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
  void dailyCommentCountRestartsAtKstMidnight() {
    Clock justAfterKstMidnight =
        Clock.fixed(Instant.parse("2026-01-01T15:00:00Z"), java.time.ZoneOffset.UTC);
    when(queries.journalCountSince(eq(USER), eq(LoyaltyLedger.EARN_COMMENT), any())).thenReturn(0L);
    when(ledger.earn(eq(USER), eq(LoyaltyLedger.EARN_COMMENT), eq("comment:56"), eq(10L)))
        .thenReturn(true);

    assertThat(activity(justAfterKstMidnight).earnComment(USER, 56L)).isTrue();
    verify(queries)
        .journalCountSince(USER, LoyaltyLedger.EARN_COMMENT, Instant.parse("2026-01-01T15:00:00Z"));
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

  @Test
  void adminHideReclaimsOotdEarnedLongerAgoThanTheWindow() {
    UUID post = UUID.randomUUID();
    when(queries.earnedJournal(USER, LoyaltyLedger.EARN_OOTD, ActivityPoints.ootdKey(post)))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.EarnedJournal(1_000L, EARNED_AT)));
    when(ledger.reverseEarned(eq(USER), anyString(), eq(1_000L))).thenReturn(true);
    ActivityPoints points =
        activity(Clock.fixed(EARNED_AT.plus(Duration.ofDays(400)), ZoneOffset.UTC));

    assertThat(points.reclaimOotdHiddenByAdmin(USER, post)).isTrue();
  }

  private static ActivityPoints.ReviewEarn earn(boolean photo, int len, long paid) {
    return new ActivityPoints.ReviewEarn(USER, ORDER, PRODUCT, photo, len, paid);
  }
}
