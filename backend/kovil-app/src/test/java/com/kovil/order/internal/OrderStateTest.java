package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OrderStateTest {

  @ParameterizedTest
  @CsvSource({
    "PENDING_PAYMENT, PAID",
    "PENDING_PAYMENT, CANCELLED",
    "PAID, PREPARING",
    "PAID, CANCELLED",
    "PREPARING, SHIPPED",
    "PREPARING, CANCELLED",
    "SHIPPED, DELIVERED",
    "DELIVERED, PURCHASE_CONFIRMED",
    "CANCELLED, REFUNDED"
  })
  void allowsTheDocumentedTransitions(OrderState from, OrderState to) {
    assertThat(from.canMoveTo(to)).isTrue();
    assertThat(from.moveTo(to)).isEqualTo(to);
  }

  @ParameterizedTest
  @CsvSource({
    "PENDING_PAYMENT, PREPARING",
    "PENDING_PAYMENT, SHIPPED",
    "PAID, SHIPPED",
    "PAID, PAID",
    "PREPARING, PAID",
    "SHIPPED, CANCELLED",
    "DELIVERED, CANCELLED",
    "PURCHASE_CONFIRMED, REFUNDED",
    "CANCELLED, PAID",
    "REFUNDED, CANCELLED"
  })
  void rejectsEverythingElseWithConflict(OrderState from, OrderState to) {
    assertThat(from.canMoveTo(to)).isFalse();
    assertThatThrownBy(() -> from.moveTo(to))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(ErrorCode.ORDER_STATE_CONFLICT));
  }

  @Test
  void cancellableOnlyBeforeShipment() {
    assertThat(OrderState.PENDING_PAYMENT.beforeShipment()).isTrue();
    assertThat(OrderState.PAID.beforeShipment()).isTrue();
    assertThat(OrderState.PREPARING.beforeShipment()).isTrue();
    assertThat(OrderState.PREPARING.buyerCancellable()).isFalse();
    assertThat(OrderState.PAID.buyerCancellable()).isTrue();
    assertThat(OrderState.PENDING_PAYMENT.buyerCancellable()).isTrue();
    assertThat(OrderState.SHIPPED.beforeShipment()).isFalse();
    assertThat(OrderState.CANCELLED.beforeShipment()).isFalse();
  }

  @Test
  void aggregateIsEarliestGroupStateIgnoringCancelled() {
    assertThat(OrderState.aggregate(List.of(OrderState.SHIPPED, OrderState.PREPARING)))
        .isEqualTo(OrderState.PREPARING);
    assertThat(OrderState.aggregate(List.of(OrderState.CANCELLED, OrderState.PAID)))
        .isEqualTo(OrderState.PAID);
    assertThat(OrderState.aggregate(List.of(OrderState.CANCELLED))).isEqualTo(OrderState.CANCELLED);
  }
}
