package com.kovil.settlement.internal;

import static com.kovil.settlement.internal.LedgerAccounts.BUYER_RECEIVABLE;
import static com.kovil.settlement.internal.LedgerAccounts.PG_CLEARING;
import static com.kovil.settlement.internal.LedgerAccounts.PLATFORM_FEE_REVENUE;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.settlement.internal.SettlementRepository.CategoryAmount;
import com.kovil.settlement.internal.SettlementRepository.PaidWith;
import com.kovil.settlement.internal.SettlementRepository.SellerOrderLine;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** BR-08 shipping in the sale amount, BR-02 category commission, BR-03 method PG fee. */
class SettlementServicePaymentTest {

  private static final Instant NOW = Instant.parse("2026-12-13T00:00:00Z");
  private static final FeePolicy DEFAULT_3 = new FeePolicy(UUID.randomUUID(), 300, 150);
  private static final FeePolicy SHOES_5 = new FeePolicy(UUID.randomUUID(), 500, 150);
  private static final long TOPS = 7L;
  private static final long SHOES = 9L;
  private static final long SELLER_A = 100L;
  private static final long SELLER_B = 200L;

  private final UUID orderId = UUID.randomUUID();
  private final UUID paymentId = UUID.randomUUID();
  private final UUID lineA = UUID.randomUUID();
  private final UUID lineB = UUID.randomUUID();
  private final SettlementRepository repository = mock(SettlementRepository.class);
  private final FeePolicyRepository policies = mock(FeePolicyRepository.class);
  private final LedgerPoster poster = mock(LedgerPoster.class);
  private SettlementService service;

  @BeforeEach
  void setUp() {
    // Seller A: 58,000 tops + 3,000 shipping. Seller B: 40,000 shoes, free shipping.
    when(repository.sellerOrders(orderId))
        .thenReturn(
            List.of(
                new SellerOrderLine(lineA, SELLER_A, 58_000L, 3_000L),
                new SellerOrderLine(lineB, SELLER_B, 40_000L, 0L)));
    when(repository.itemsByCategory(orderId))
        .thenReturn(
            List.of(
                new CategoryAmount(lineA, TOPS, 58_000L),
                new CategoryAmount(lineB, SHOES, 40_000L)));
    when(policies.current(null, NOW)).thenReturn(DEFAULT_3);
    when(policies.current(TOPS, NOW)).thenReturn(DEFAULT_3);
    when(policies.current(SHOES, NOW)).thenReturn(SHOES_5);
    service =
        new SettlementService(
            repository,
            policies,
            poster,
            mock(SettlementPosting.class),
            Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void eachSellerLineSettlesItemsPlusShippingAtItsCategoryAndMethodRates() {
    // Arrange: Korean card at 2.2 %
    when(repository.paidWith(paymentId))
        .thenReturn(Optional.of(new PaidWith("CARD", "신한카드", null)));
    when(policies.paymentMethodBp("DOMESTIC_CARD", NOW)).thenReturn(Optional.of(220));

    // Act: buyer paid 98,000 + 3,000 shipping - 5,000 coupon - 1,000 points = 95,000
    service.onPaymentConfirmed(orderId, paymentId, 95_000L);

    // Assert: A 61,000 -> 1,830 + 1,342; B 40,000 at 5 % -> 2,000 + 880
    verify(repository)
        .insertPending(
            lineA,
            orderId,
            SELLER_A,
            new FeePolicy(DEFAULT_3.id(), 300, 220),
            new FeeSplit(61_000L, 1_830L, 1_342L, 57_828L));
    verify(repository)
        .insertPending(
            lineB,
            orderId,
            SELLER_B,
            new FeePolicy(SHOES_5.id(), 500, 220),
            new FeeSplit(40_000L, 2_000L, 880L, 37_120L));
  }

  @Test
  void shippingIsHeldForTheSellerAndOnlyTheDiscountsAreKovilCost() {
    when(repository.paidWith(paymentId))
        .thenReturn(Optional.of(new PaidWith("CARD", "VISA", null)));
    when(policies.paymentMethodBp("OVERSEAS_CARD", NOW)).thenReturn(Optional.of(340));

    service.onPaymentConfirmed(orderId, paymentId, 95_000L);

    // Gross 101,000 owed to sellers; Kovil funds the 6,000 coupon and points discount.
    verify(poster)
        .postOnce(
            "payment_confirmed",
            paymentId,
            List.of(
                new JournalLine(PG_CLEARING, 95_000L),
                new JournalLine(BUYER_RECEIVABLE, -101_000L),
                new JournalLine(PLATFORM_FEE_REVENUE, 6_000L)));
  }

  @Test
  void unknownPaymentMethodFallsBackToTheDefaultPolicyPgRate() {
    when(repository.paidWith(paymentId)).thenReturn(Optional.empty());

    service.onPaymentConfirmed(orderId, paymentId, 101_000L);

    verify(repository)
        .insertPending(
            eq(lineA),
            eq(orderId),
            eq(SELLER_A),
            eq(new FeePolicy(DEFAULT_3.id(), 300, 150)),
            eq(new FeeSplit(61_000L, 1_830L, 915L, 58_255L)));
  }

  @Test
  void methodWithoutARateRowFallsBackToTheDefaultPolicyPgRate() {
    when(repository.paidWith(paymentId))
        .thenReturn(Optional.of(new PaidWith("TRANSFER", null, null)));
    when(policies.paymentMethodBp("BANK_TRANSFER", NOW)).thenReturn(Optional.empty());

    service.onPaymentConfirmed(orderId, paymentId, 101_000L);

    verify(repository)
        .insertPending(
            eq(lineB),
            eq(orderId),
            eq(SELLER_B),
            eq(new FeePolicy(SHOES_5.id(), 500, 150)),
            any(FeeSplit.class));
  }

  @Test
  void sellerLineWithoutItemRowsFailsSoTheEventIsRetried() {
    when(repository.paidWith(paymentId)).thenReturn(Optional.empty());
    when(repository.itemsByCategory(orderId))
        .thenReturn(List.of(new CategoryAmount(lineA, TOPS, 58_000L)));

    assertThatThrownBy(() -> service.onPaymentConfirmed(orderId, paymentId, 101_000L))
        .isInstanceOf(IllegalStateException.class);
  }
}
