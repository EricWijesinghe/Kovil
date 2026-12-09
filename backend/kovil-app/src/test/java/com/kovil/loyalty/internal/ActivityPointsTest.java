package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.review.api.ReviewPurchasePort;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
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
      new LoyaltyPointsProperties(false, null, null, null, null, null, null, null, null);
  private final ReviewPurchasePort purchases = mock(ReviewPurchasePort.class);

  private ActivityPoints activity(Clock clock) {
    return new ActivityPoints(ledger, repo, queries, props, clock, purchases);
  }

  @Test
  void photoReviewEarnsPhotoRateAndTextNeedsTwentyChars() {
    ActivityPoints points = activity(Clock.systemUTC());

    assertThat(points.reviewPoints(true, 0)).isEqualTo(500L);
    assertThat(points.reviewPoints(false, 20)).isEqualTo(100L);
    assertThat(points.reviewPoints(false, 19)).isZero();
  }

  @Test
  void reviewEarnKeyedByOrderItemSoAReplayPostsNothing() {
    when(ledger.earn(anyLong(), any(), any(), anyLong())).thenReturn(false);

    boolean granted = activity(Clock.systemUTC()).earnReview(USER, ORDER, PRODUCT, false, 30);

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
  void commentUnderTheCapEarnsTenPoints() {
    Clock clock = Clock.fixed(Instant.parse("2026-01-01T03:00:00Z"), java.time.ZoneOffset.UTC);
    when(queries.journalCountSince(eq(USER), eq(LoyaltyLedger.EARN_COMMENT), any())).thenReturn(9L);
    when(ledger.earn(eq(USER), eq(LoyaltyLedger.EARN_COMMENT), eq("comment:55"), eq(10L)))
        .thenReturn(true);

    assertThat(activity(clock).earnComment(USER, 55L)).isTrue();
    verify(repo).lockActivity(USER);
  }

  @Test
  void ootdRewardsOnlyVerifiedPurchasesOncePerProduct() {
    UUID bought = UUID.randomUUID();
    UUID notBought = UUID.randomUUID();
    when(purchases.findDeliveredPurchase(USER, bought))
        .thenReturn(Optional.of(new ReviewPurchasePort.DeliveredPurchase(ORDER, ORDER)));
    when(purchases.findDeliveredPurchase(USER, notBought)).thenReturn(Optional.empty());
    when(ledger.earn(eq(USER), eq(LoyaltyLedger.EARN_OOTD), eq("ootd:" + bought), eq(1_000L)))
        .thenReturn(true);

    long granted = activity(Clock.systemUTC()).earnOotd(USER, List.of(bought, notBought));

    assertThat(granted).isEqualTo(1_000L);
    verify(ledger, never())
        .earn(anyLong(), eq(LoyaltyLedger.EARN_OOTD), eq("ootd:" + notBought), anyLong());
  }

  @Test
  void ootdWithNoPurchasedTagEarnsNothing() {
    assertThat(activity(Clock.systemUTC()).earnOotd(USER, List.of())).isZero();
    verify(ledger, never()).earn(anyLong(), any(), any(), anyLong());
  }

  private String key() {
    return "review:" + ORDER + ":" + PRODUCT;
  }
}
