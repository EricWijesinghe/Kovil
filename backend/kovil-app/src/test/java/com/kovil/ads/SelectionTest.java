package com.kovil.ads;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.ads.Selection.Auction;
import com.kovil.ads.Selection.Candidate;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SelectionTest {

  private static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
  private static final UUID B = UUID.fromString("00000000-0000-0000-0000-00000000000b");
  private static final UUID C = UUID.fromString("00000000-0000-0000-0000-00000000000c");

  private static Candidate cand(UUID id, long bid, double pctr, int weight) {
    return new Candidate(UUID.randomUUID(), id, "A", bid, pctr, weight);
  }

  @Test
  void winnerWithHigherScoreWinsEvenWithLowerBid() {
    // A: 1000*0.02=20, B: 800*0.05=40 -> B wins and pays its own bid (first price)
    Candidate a = cand(A, 1000, 0.02, 1);
    Candidate b = cand(B, 800, 0.05, 1);
    Auction result = Selection.auction(List.of(a, b), 10).orElseThrow();
    assertThat(result.winner().creativeId()).isEqualTo(B);
    assertThat(result.clearingKrw()).isEqualTo(800L);
  }

  @Test
  void firstPriceWinnerPaysOwnBidNotRunnerUp() {
    // winner 1000*0.05=50; runner 500*0.04=20 -> winner pays 1000, not the runner-up price
    Candidate winner = cand(A, 1000, 0.05, 1);
    Candidate runner = cand(B, 500, 0.04, 1);
    Auction result = Selection.auction(List.of(runner, winner), 10).orElseThrow();
    assertThat(result.winner().creativeId()).isEqualTo(A);
    assertThat(result.clearingKrw()).isEqualTo(1000L);
  }

  @Test
  void winnerPaysBidAndNeverBelowReserve() {
    Auction result = Selection.auction(List.of(cand(A, 300, 0.01, 1)), 50).orElseThrow();
    assertThat(result.clearingKrw()).isEqualTo(300L);
    Auction atReserve = Selection.auction(List.of(cand(A, 50, 0.01, 1)), 50).orElseThrow();
    assertThat(atReserve.clearingKrw()).isEqualTo(50L);
  }

  @Test
  void bidsBelowReserveAreExcluded() {
    assertThat(Selection.auction(List.of(cand(A, 20, 0.5, 1)), 50)).isEmpty();
  }

  @Test
  void tieBreaksOnCreativeIdForDeterminism() {
    Candidate first = cand(A, 100, 0.1, 1);
    Candidate second = cand(B, 100, 0.1, 1);
    assertThat(Selection.auction(List.of(second, first), 10).orElseThrow().winner().creativeId())
        .isEqualTo(A);
  }

  @Test
  void fixedPickFollowsWeights() {
    List<Candidate> pool = List.of(cand(A, 1, 1, 1), cand(B, 1, 1, 3));
    assertThat(Selection.pickFixed(pool, 0).orElseThrow().creativeId()).isEqualTo(A);
    assertThat(Selection.pickFixed(pool, 1).orElseThrow().creativeId()).isEqualTo(B);
    assertThat(Selection.pickFixed(pool, 3).orElseThrow().creativeId()).isEqualTo(B);
    assertThat(Selection.pickFixed(pool, -1).orElseThrow().creativeId()).isEqualTo(B);
  }

  @Test
  void fixedPickEmptyPoolIsEmpty() {
    assertThat(Selection.pickFixed(List.of(), 7)).isEmpty();
    assertThat(Selection.pickFixed(List.of(cand(C, 1, 1, 0)), 7)).isEmpty();
  }

  @Test
  void pacingEvenSpreadsBudgetLinearly() {
    Instant start = Instant.parse("2026-01-01T00:00:00Z");
    Instant end = start.plusSeconds(100);
    assertThat(Pacing.allowedSpendKrw(1000, start, end, start.plusSeconds(25), true))
        .isEqualTo(250L);
    assertThat(Pacing.allowedSpendKrw(1000, start, end, start.minusSeconds(1), true)).isZero();
    assertThat(Pacing.allowedSpendKrw(1000, start, end, end.plusSeconds(1), true)).isEqualTo(1000L);
    assertThat(Pacing.allowedSpendKrw(1000, start, end, start.plusSeconds(1), false))
        .isEqualTo(1000L);
  }

  @Test
  void pacingHandlesLargeBudgetsWithoutOverflow() {
    Instant start = Instant.parse("2026-01-01T00:00:00Z");
    long yearSeconds = 3600L * 24 * 365;
    Instant end = start.plusSeconds(yearSeconds);
    long budget = 9_000_000_000_000L;
    long half =
        Pacing.allowedSpendKrw(budget, start, end, start.plusSeconds(yearSeconds / 2), true);
    assertThat(half).isEqualTo(budget / 2);
  }
}
