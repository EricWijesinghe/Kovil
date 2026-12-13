package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class OrderListFilterTest {

  @Test
  void blankMeansAll() {
    assertThat(OrderListFilter.parse(null)).isEqualTo(OrderListFilter.ALL);
    assertThat(OrderListFilter.parse("  ")).isEqualTo(OrderListFilter.ALL);
  }

  @Test
  void acceptsChipNamesCaseInsensitively() {
    assertThat(OrderListFilter.parse("shipped")).isEqualTo(OrderListFilter.SHIPPED);
    assertThat(OrderListFilter.parse("Cancelled")).isEqualTo(OrderListFilter.CANCELLED);
  }

  @Test
  void rejectsUnknownValuesInsteadOfListingEverything() {
    assertThatThrownBy(() -> OrderListFilter.parse("PAID; DROP TABLE orders"))
        .isInstanceOf(ApiException.class);
  }
}
