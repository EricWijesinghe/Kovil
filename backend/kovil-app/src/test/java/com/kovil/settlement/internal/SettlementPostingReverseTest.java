package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.settlement.internal.SettlementRepository.SettlementRow;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SettlementPostingReverseTest {

  private static final long SELLER = 42L;
  // gross 1000 = commission 60 + pg 40 + payable 900
  private static final FeeSplit SPLIT = new FeeSplit(1000L, 60L, 40L, 900L);

  private final UUID sellerOrderId = UUID.randomUUID();
  private final UUID refundId = UUID.randomUUID();
  private final SettlementRepository repository = mock(SettlementRepository.class);
  private final LedgerPoster poster = mock(LedgerPoster.class);
  private final SettlementPosting posting =
      new SettlementPosting(
          repository, poster, Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC));

  private void line(String status, long refundedPayable, long refundedFee) {
    SettlementRow row =
        new SettlementRow(sellerOrderId, SELLER, status, SPLIT, refundedPayable, refundedFee);
    when(repository.lockRow(sellerOrderId)).thenReturn(Optional.of(row));
    when(poster.postOnce(anyString(), any(), any())).thenReturn(Optional.of(UUID.randomUUID()));
  }

  @Test
  void partialRefundOfPendingLineReducesOnlyAndIssuesRefund() {
    line("PENDING", 0, 0);

    assertThat(posting.reverse(refundId, sellerOrderId, 400L)).isTrue();

    // fee share round(100 * 400 / 1000) = 40, payable share 360
    verify(repository).applyRefund(sellerOrderId, 360L, 40L, "PENDING");
    verify(poster)
        .postOnce("refund_issued", refundId, LedgerJournals.refundIssued(SELLER, 400L, 0L, 0L));
    verify(poster, never()).postOnce(eq("refund_reversal"), any(), any());
  }

  @Test
  void partialRefundOfReleasedLineClawsBackSellerShare() {
    line("RELEASED", 0, 0);

    posting.reverse(refundId, sellerOrderId, 400L);

    verify(poster)
        .postOnce(
            "refund_reversal", refundId, LedgerJournals.releaseReversed(SELLER, 400L, 360L, 40L));
    verify(repository).applyRefund(sellerOrderId, 360L, 40L, "RELEASED");
  }

  @Test
  void replayedRefundIsNoOp() {
    line("RELEASED", 0, 0);
    when(poster.postOnce(eq("refund_issued"), any(), any())).thenReturn(Optional.empty());

    assertThat(posting.reverse(refundId, sellerOrderId, 400L)).isFalse();
    verify(repository, never()).applyRefund(any(), any(Long.class), any(Long.class), any());
  }

  @Test
  void refundBeyondUnrefundedGrossIsRejected() {
    line("PENDING", 360, 40);

    assertThatThrownBy(() -> posting.reverse(refundId, sellerOrderId, 601L))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void finalPartialRefundReversesLineAndSettlesRemainder() {
    line("PENDING", 360, 40);

    posting.reverse(refundId, sellerOrderId, 600L);

    // cumulative fee after 1000 refunded is the full 100, so this step takes 60 and payable 540
    verify(repository).applyRefund(sellerOrderId, 540L, 60L, "REVERSED");
  }

  @Test
  void cumulativeFeeShareNeverExceedsFeeAndSumsToFee() {
    for (long gross = 1L; gross <= 60L; gross++) {
      for (long fee = 0L; fee <= gross; fee++) {
        FeeSplit split = new FeeSplit(gross, fee, 0L, gross - fee);
        for (long refunded = 0L; refunded <= gross; refunded++) {
          long share = SettlementPosting.cumulativeFeeShare(split, refunded);
          assertThat(share).isBetween(0L, fee);
        }
        assertThat(SettlementPosting.cumulativeFeeShare(split, gross)).isEqualTo(fee);
      }
    }
  }

  @Test
  void cancelReversesEveryOpenLineByItsUnrefundedGross() {
    UUID other = UUID.randomUUID();
    UUID orderId = UUID.randomUUID();
    SettlementRepository repo = mock(SettlementRepository.class);
    SettlementPosting posting = mock(SettlementPosting.class);
    SettlementRow partlyReturned =
        new SettlementRow(sellerOrderId, SELLER, "RELEASED", SPLIT, 360L, 40L);
    SettlementRow untouched = new SettlementRow(other, SELLER, "PENDING", SPLIT, 0L, 0L);
    when(repo.openLines(orderId)).thenReturn(List.of(partlyReturned, untouched));

    new SettlementService(
            repo,
            mock(FeePolicyRepository.class),
            poster,
            posting,
            Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC))
        .onOrderCancelled(orderId);

    verify(posting).reverse(sellerOrderId, sellerOrderId, 600L);
    verify(posting).reverse(other, other, 1000L);
  }
}
