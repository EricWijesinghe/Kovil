package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.internal.RefundCalculator.Coupon;
import com.kovil.returns.internal.RefundCalculator.Returned;
import com.kovil.returns.internal.RefundCalculator.Step;
import java.util.List;
import org.junit.jupiter.api.Test;

class RefundCalculatorTest {

  private static final long SELLER_1 = 1L;
  private static final long SELLER_2 = 2L;

  /** ADR-MRP-1 example: subtotal 100,000, platform coupon 10,000, min spend 80,000. */
  private static final Coupon PLATFORM_MIN_80K =
      new Coupon("c", true, 0L, 80_000L, 10_000L, 100_000L);

  @Test
  void withdrawnCouponRefundsReturnedLineMinusWholeDiscount() {
    // Arrange: A 60,000 returned; remaining 40,000 is below 80,000, so the coupon is withdrawn.
    List<Returned> a = List.of(new Returned(SELLER_1, 60_000L));

    // Act
    Step step = RefundCalculator.step(List.of(PLATFORM_MIN_80K), List.of(), a, SELLER_1);

    // Assert: 60,000 - 10,000 = 50,000; A + B = 50,000 + 40,000 = 90,000 paid.
    assertThat(step.refundKrw()).isEqualTo(50_000L);
    assertThat(step.recoveryKrw()).isEqualTo(10_000L);
    assertThat(step.platformRecoveryKrw()).isEqualTo(10_000L);
    assertThat(step.coupons().get(0).withdrawn()).isTrue();
  }

  @Test
  void proportionalCouponKeepsPartOfDiscountWhenMinSpendStillMet() {
    // Arrange: same order, minimum spend 30,000 so 40,000 remaining keeps the coupon.
    Coupon minThirty = new Coupon("c", true, 0L, 30_000L, 10_000L, 100_000L);
    List<Returned> a = List.of(new Returned(SELLER_1, 60_000L));

    // Act
    Step step = RefundCalculator.step(List.of(minThirty), List.of(), a, SELLER_1);

    // Assert: deduction 10,000 * 60,000 / 100,000 = 6,000; refund 54,000.
    assertThat(step.refundKrw()).isEqualTo(54_000L);
    assertThat(step.recoveryKrw()).isEqualTo(6_000L);
    assertThat(step.coupons().get(0).withdrawn()).isFalse();
  }

  @Test
  void secondPartialReturnRefundsOnlyTheChangeInCumulativeRefund() {
    // Arrange: A already returned (refund 50,000); now B 40,000 returned, coupon stays withdrawn.
    List<Returned> a = List.of(new Returned(SELLER_1, 60_000L));
    List<Returned> b = List.of(new Returned(SELLER_1, 40_000L));

    // Act
    Step step = RefundCalculator.step(List.of(PLATFORM_MIN_80K), a, b, SELLER_1);

    // Assert: cumulative 100,000 - 10,000 = 90,000; delta 40,000; B gives up nothing extra.
    assertThat(step.refundKrw()).isEqualTo(40_000L);
    assertThat(step.recoveryKrw()).isZero();
  }

  @Test
  void hundredPercentPlatformCouponRefundsNothingWhileItStays() {
    // Arrange: 100% coupon (discount equals subtotal), no minimum, return the whole 60,000 line.
    Coupon full = new Coupon("c", true, 0L, 0L, 100_000L, 100_000L);
    List<Returned> a = List.of(new Returned(SELLER_1, 60_000L));

    // Act
    Step step = RefundCalculator.step(List.of(full), List.of(), a, SELLER_1);

    // Assert: the buyer paid nothing for A, so nothing comes back.
    assertThat(step.refundKrw()).isZero();
    assertThat(step.recoveryKrw()).isEqualTo(60_000L);
  }

  @Test
  void hundredPercentCouponWithMinSpendFloorsRefundAtZero() {
    // Arrange: 100% coupon with minimum 80,000; returning 60,000 withdraws the discount.
    Coupon full = new Coupon("c", true, 0L, 80_000L, 100_000L, 100_000L);
    List<Returned> a = List.of(new Returned(SELLER_1, 60_000L));

    // Act
    Step step = RefundCalculator.step(List.of(full), List.of(), a, SELLER_1);

    // Assert: 60,000 - 100,000 would be negative; the refund floors at zero.
    assertThat(step.refundKrw()).isZero();
    assertThat(step.recoveryKrw()).isEqualTo(60_000L);
  }

  @Test
  void sellerFundedCouponRecoveryGoesToThatSellerOnly() {
    // Arrange: seller 1 coupon 10,000 on its own 60,000 subtotal, minimum 0, A is seller 1's line.
    Coupon seller1 = new Coupon("s", false, SELLER_1, 0L, 10_000L, 60_000L);
    List<Returned> a = List.of(new Returned(SELLER_1, 60_000L));

    // Act
    Step step = RefundCalculator.step(List.of(seller1), List.of(), a, SELLER_1);

    // Assert: deduction 10,000 * 60,000 / 60,000 = 10,000, all of it seller-funded.
    assertThat(step.refundKrw()).isEqualTo(50_000L);
    assertThat(step.sellerRecoveryKrw()).isEqualTo(10_000L);
    assertThat(step.platformRecoveryKrw()).isZero();
  }

  @Test
  void returnFromOtherSellerLeavesSellerCouponUntouched() {
    // Arrange: seller 1 coupon; buyer returns seller 2's line B 40,000.
    Coupon seller1 = new Coupon("s", false, SELLER_1, 0L, 10_000L, 60_000L);
    List<Returned> b = List.of(new Returned(SELLER_2, 40_000L));

    // Act
    Step step = RefundCalculator.step(List.of(seller1), List.of(), b, SELLER_2);

    // Assert
    assertThat(step.refundKrw()).isEqualTo(40_000L);
    assertThat(step.recoveryKrw()).isZero();
  }

  @Test
  void multipleSellersSplitPlatformAndSellerRecovery() {
    // Arrange: platform 10,000 on 100,000 (min 0), seller 1 coupon 5,000 on 60,000 (min 0).
    Coupon platform = new Coupon("p", true, 0L, 0L, 10_000L, 100_000L);
    Coupon seller1 = new Coupon("s", false, SELLER_1, 0L, 5_000L, 60_000L);
    List<Returned> a = List.of(new Returned(SELLER_1, 60_000L));

    // Act
    Step step = RefundCalculator.step(List.of(platform, seller1), List.of(), a, SELLER_1);

    // Assert: platform 6,000 + seller 5,000 = 11,000 recovered; refund 49,000.
    assertThat(step.refundKrw()).isEqualTo(49_000L);
    assertThat(step.platformRecoveryKrw()).isEqualTo(6_000L);
    assertThat(step.sellerRecoveryKrw()).isEqualTo(5_000L);
  }

  @Test
  void laterClawbackNeedRefundsZeroAndKeepsDifferenceWithPlatform() {
    // Arrange: min 95,000 keeps a 500 deduction on a 5,000 return; the next 1,000 withdraws it.
    Coupon tight = new Coupon("c", true, 0L, 95_000L, 10_000L, 100_000L);
    List<Returned> first = List.of(new Returned(SELLER_1, 5_000L));
    List<Returned> second = List.of(new Returned(SELLER_1, 1_000L));

    // Act
    Step firstStep = RefundCalculator.step(List.of(tight), List.of(), first, SELLER_1);
    Step secondStep = RefundCalculator.step(List.of(tight), first, second, SELLER_1);

    // Assert: 5,000 - 500 = 4,500 back; then the cumulative value would go negative, so refund 0.
    assertThat(firstStep.refundKrw()).isEqualTo(4_500L);
    assertThat(secondStep.refundKrw()).isZero();
    assertThat(secondStep.recoveryKrw()).isEqualTo(1_000L);
    // The 9,500 clawback exceeds the 1,000 recovered; KOVIL absorbs the 8,500 (ADR-MRP-1 rev.1).
    assertThat(secondStep.absorbedKrw()).isEqualTo(8_500L);
  }

  @Test
  void fullOrderReturnedInPiecesRefundsExactlyWhatWasPaid() {
    // Arrange: paid 90,000 (subtotal 100,000 less 10,000), returned in three pieces.
    Coupon coupon = new Coupon("c", true, 0L, 0L, 10_000L, 100_000L);
    List<Returned> pieceOne = List.of(new Returned(SELLER_1, 30_000L));
    List<Returned> pieceTwo = List.of(new Returned(SELLER_1, 30_000L));
    List<Returned> pieceThree = List.of(new Returned(SELLER_2, 40_000L));

    // Act
    Step one = RefundCalculator.step(List.of(coupon), List.of(), pieceOne, SELLER_1);
    Step two = RefundCalculator.step(List.of(coupon), pieceOne, pieceTwo, SELLER_1);
    List<Returned> firstTwo = List.of(pieceOne.get(0), pieceTwo.get(0));
    Step three = RefundCalculator.step(List.of(coupon), firstTwo, pieceThree, SELLER_2);

    // Assert: refunds add up to the 90,000 captured, nothing more.
    assertThat(one.refundKrw() + two.refundKrw() + three.refundKrw()).isEqualTo(90_000L);
  }

  @Test
  void absorbedIsZeroWhenRecoveryCoversTheClawback() {
    // Arrange: 100% platform coupon, 10,000 on a 60,000 return; the buyer keeps all 60,000.
    Coupon full = new Coupon("c", true, 0L, 0L, 100_000L, 100_000L);

    // Act
    Step step =
        RefundCalculator.step(
            List.of(full), List.of(), List.of(new Returned(SELLER_1, 60_000L)), SELLER_1);

    // Assert: clawback 60,000 equals the recovery, so nothing is absorbed.
    assertThat(step.absorbedKrw()).isZero();
  }

  @Test
  void buyerPaysShippingForChangeOfMindAndSizeFit() {
    assertThat(RefundCalculator.buyerShippingKrw(ReturnReason.CHANGED_MIND, 3000L))
        .isEqualTo(3000L);
    assertThat(RefundCalculator.buyerShippingKrw(ReturnReason.SIZE_MISMATCH, 3000L))
        .isEqualTo(3000L);
    assertThat(RefundCalculator.buyerShippingKrw(ReturnReason.DEFECTIVE, 3000L)).isZero();
    assertThat(RefundCalculator.buyerShippingKrw(ReturnReason.WRONG_ITEM, 3000L)).isZero();
    assertThat(RefundCalculator.buyerShippingKrw(ReturnReason.ARRIVED_LATE, 3000L)).isZero();
    assertThat(RefundCalculator.buyerShippingKrw(null, 3000L)).isZero();
  }

  @Test
  void refundIsReducedByBuyerShippingOnlyWhenBuyerPays() {
    assertThat(RefundCalculator.refundAfterShipping(50_000L, ReturnReason.CHANGED_MIND))
        .isEqualTo(50_000L - RefundCalculator.RETURN_SHIPPING_FEE_KRW);
    assertThat(RefundCalculator.refundAfterShipping(50_000L, ReturnReason.DEFECTIVE))
        .isEqualTo(50_000L);
  }

  @Test
  void refundNeverGoesBelowZero() {
    assertThat(RefundCalculator.refundAfterShipping(2_000L, ReturnReason.SIZE_MISMATCH)).isZero();
  }
}
