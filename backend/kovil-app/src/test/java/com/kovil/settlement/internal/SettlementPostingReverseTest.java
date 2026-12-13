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
    when(repository.shippingKrw(sellerOrderId)).thenReturn(100L);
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
  void cancelReversesTheOpenItemsAndTheBuyerShippingOfTheLine() {
    // Arrange: gross 1000 = 900 items + 100 shipping; the cancel refunds both to the buyer
    line("PENDING", 0, 0);

    // Act
    assertThat(posting.cancel(sellerOrderId, 900L, 50L, 0L)).isTrue();

    // Assert: the whole line is reversed, cash back = 1000 - 50 coupon recovery
    verify(poster)
        .postOnce(
            "refund_issued", sellerOrderId, LedgerJournals.refundIssued(SELLER, 1000L, 50L, 0L));
    verify(repository).applyRefund(sellerOrderId, 900L, 100L, "REVERSED");
  }

  @Test
  void cancelAfterAPartialReturnReversesOnlyWhatIsLeft() {
    // Arrange: 400 of items already refunded (360 payable + 40 fee)
    line("RELEASED", 360, 40);

    // Act
    posting.cancel(sellerOrderId, 500L, 0L, 0L);

    // Assert: remaining 600 (500 items + 100 shipping) clawed back
    verify(poster)
        .postOnce(
            "refund_reversal",
            sellerOrderId,
            LedgerJournals.releaseReversed(SELLER, 600L, 540L, 60L));
    verify(repository).applyRefund(sellerOrderId, 540L, 60L, "REVERSED");
  }

  @Test
  void cancelWhoseItemsLeaveMoreThanTheShippingUnreversedIsRejected() {
    // Arrange: remaining 1000 but only 800 of items priced: 200 left exceeds 100 shipping
    line("PENDING", 0, 0);

    // Act and assert: ledger and cash refund would diverge, so fail loudly
    assertThatThrownBy(() -> posting.cancel(sellerOrderId, 800L, 0L, 0L))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void cancelOfMoreItemsThanTheLineHoldsIsRejected() {
    line("PENDING", 0, 0);

    assertThatThrownBy(() -> posting.cancel(sellerOrderId, 1001L, 0L, 0L))
        .isInstanceOf(IllegalArgumentException.class);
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
}
