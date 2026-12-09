package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class OrderListFilterTest {

  @Test
  void blankOrNullMeansAllOrders() {
    assertThat(OrderListFilter.parse(null)).isEqualTo(OrderListFilter.ALL);
    assertThat(OrderListFilter.parse("  ")).isEqualTo(OrderListFilter.ALL);
    assertThat(OrderListFilter.ALL.predicate()).isEmpty();
  }

  @Test
  void chipValuesParseCaseInsensitively() {
    assertThat(OrderListFilter.parse("paid")).isEqualTo(OrderListFilter.PAID);
    assertThat(OrderListFilter.parse(" Preparing ")).isEqualTo(OrderListFilter.PREPARING);
    assertThat(OrderListFilter.parse("SHIPPED")).isEqualTo(OrderListFilter.SHIPPED);
    assertThat(OrderListFilter.parse("delivered")).isEqualTo(OrderListFilter.DELIVERED);
    assertThat(OrderListFilter.parse("cancelled")).isEqualTo(OrderListFilter.CANCELLED);
  }

  @Test
  void unknownValueIsBadRequestAndNeverReachesSql() {
    assertThatThrownBy(() -> OrderListFilter.parse("paid; DROP TABLE orders"))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.BAD_REQUEST));
  }

  @Test
  void everyFilteredChipHasAPredicateOnTheOrderAlias() {
    for (OrderListFilter f : OrderListFilter.values()) {
      if (f != OrderListFilter.ALL) {
        assertThat(f.predicate()).contains("o.");
      }
    }
  }
}
