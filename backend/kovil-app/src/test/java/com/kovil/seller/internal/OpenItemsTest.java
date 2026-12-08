package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OpenItemsTest {

  @ParameterizedTest(name = "orders={0} claims={1} holds={2}")
  @CsvSource({
    "0, 0, 0",
    "1, 0, 0",
    "0, 1, 0",
    "0, 0, 1",
    "1, 1, 0",
    "1, 0, 1",
    "0, 1, 1",
    "1, 1, 1"
  })
  void withdrawalIsBlockedWheneverAnyKindIsOpen(long orders, long claims, long holds) {
    OpenItems open = new OpenItems(orders, claims, holds);

    assertThat(open.clear()).isEqualTo(orders == 0 && claims == 0 && holds == 0);
  }

  @Test
  void summaryNamesOnlyTheOpenKinds() {
    assertThat(new OpenItems(2, 0, 1).summary())
        .isEqualTo("Withdrawal is not allowed yet: 2 open orders, 1 settlement holds still open");
  }

  @Test
  void summaryListsClaimsWhenOnlyClaimsAreOpen() {
    assertThat(new OpenItems(0, 1, 0).summary())
        .isEqualTo("Withdrawal is not allowed yet: 1 open claims still open");
  }
}
