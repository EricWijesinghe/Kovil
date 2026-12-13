package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.settlement.internal.SellerLineFees.PolicyAmount;
import com.kovil.settlement.internal.SellerLineFees.Quote;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerLineFeesTest {

  private static final FeePolicy DEFAULT_3 = new FeePolicy(UUID.randomUUID(), 300, 150);
  private static final FeePolicy SHOES_5 = new FeePolicy(UUID.randomUUID(), 500, 150);

  @Test
  void saleAmountIsItemsPlusShippingAndSnapshotCarriesTheMethodRate() {
    // Arrange: 58,000 items, 3,000 shipping, 3 % commission, domestic card 2.2 %
    List<PolicyAmount> items = List.of(new PolicyAmount(DEFAULT_3, 58_000L));

    // Act
    Quote quote = SellerLineFees.quote(items, 58_000L, 3_000L, 220);

    // Assert
    assertThat(quote.split()).isEqualTo(new FeeSplit(61_000L, 1_830L, 1_342L, 57_828L));
    assertThat(quote.snapshot()).isEqualTo(new FeePolicy(DEFAULT_3.id(), 300, 220));
  }

  @Test
  void shippingTakesTheRateOfTheLargestCategoryAndEachCategoryKeepsItsOwnRate() {
    // Arrange: 20,000 at 3 % and 40,000 shoes at 5 %, shipping 3,000 joins the shoes bucket
    List<PolicyAmount> items =
        List.of(new PolicyAmount(DEFAULT_3, 20_000L), new PolicyAmount(SHOES_5, 40_000L));

    // Act
    Quote quote = SellerLineFees.quote(items, 60_000L, 3_000L, 340);

    // Assert: 600 + 2,150 commission, pg 63,000 * 3.4 % = 2,142
    assertThat(quote.split()).isEqualTo(new FeeSplit(63_000L, 2_750L, 2_142L, 58_108L));
    assertThat(quote.snapshot()).isEqualTo(new FeePolicy(SHOES_5.id(), 500, 340));
  }

  @Test
  void categoriesResolvingToOnePolicyAreRoundedOnce() {
    // Arrange: two categories on the default policy, 333 + 333 at 3 %
    List<PolicyAmount> items =
        List.of(new PolicyAmount(DEFAULT_3, 333L), new PolicyAmount(DEFAULT_3, 333L));

    // Act
    Quote quote = SellerLineFees.quote(items, 666L, 0L, 0);

    // Assert: floor(666 * 3 %) = 19, not 9 + 9
    assertThat(quote.split().commissionKrw()).isEqualTo(19L);
  }

  @Test
  void tieOnAmountKeepsTheFirstPolicyForShipping() {
    List<PolicyAmount> items =
        List.of(new PolicyAmount(SHOES_5, 10_000L), new PolicyAmount(DEFAULT_3, 10_000L));

    Quote quote = SellerLineFees.quote(items, 20_000L, 2_000L, 0);

    assertThat(quote.snapshot().id()).isEqualTo(SHOES_5.id());
    assertThat(quote.split().commissionKrw()).isEqualTo(600L + 300L);
  }

  @Test
  void itemsThatDoNotAddUpToTheSellerSubtotalFailLoudly() {
    List<PolicyAmount> items = List.of(new PolicyAmount(DEFAULT_3, 57_000L));

    assertThatThrownBy(() -> SellerLineFees.quote(items, 58_000L, 3_000L, 220))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void noItemsOrNegativeShippingIsRejected() {
    assertThatThrownBy(() -> SellerLineFees.quote(List.of(), 0L, 0L, 220))
        .isInstanceOf(IllegalStateException.class);
    List<PolicyAmount> items = List.of(new PolicyAmount(DEFAULT_3, 1_000L));
    assertThatThrownBy(() -> SellerLineFees.quote(items, 1_000L, -1L, 220))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
