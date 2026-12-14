package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.CANCELLED;
import static com.kovil.order.internal.OrderState.DELIVERED;
import static com.kovil.order.internal.OrderState.PAID;
import static com.kovil.order.internal.OrderState.PREPARING;
import static com.kovil.order.internal.OrderState.REFUNDED;
import static com.kovil.order.internal.OrderState.SHIPPED;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Item-to-group and group-to-order rollup: the earliest live state wins, cancelled ones are
 * skipped.
 */
class OrderStateAggregateTest {

  @Test
  void allItemsShippedMakesGroupShipped() {
    assertThat(OrderState.aggregate(List.of(SHIPPED, SHIPPED))).isEqualTo(SHIPPED);
  }

  @Test
  void partiallyShippedGroupStaysPreparing() {
    assertThat(OrderState.aggregate(List.of(SHIPPED, PREPARING, SHIPPED))).isEqualTo(PREPARING);
  }

  @Test
  void singleItemGroupFollowsItsItem() {
    assertThat(OrderState.aggregate(List.of(PREPARING))).isEqualTo(PREPARING);
    assertThat(OrderState.aggregate(List.of(SHIPPED))).isEqualTo(SHIPPED);
  }

  @Test
  void cancelledItemDoesNotHoldBackShipment() {
    assertThat(OrderState.aggregate(List.of(SHIPPED, CANCELLED))).isEqualTo(SHIPPED);
    assertThat(OrderState.aggregate(List.of(SHIPPED, REFUNDED))).isEqualTo(SHIPPED);
  }

  @Test
  void allItemsCancelledOrNoItemsIsCancelled() {
    assertThat(OrderState.aggregate(List.of(CANCELLED, REFUNDED))).isEqualTo(CANCELLED);
    assertThat(OrderState.aggregate(List.of())).isEqualTo(CANCELLED);
  }

  @Test
  void earlierShippedItemHoldsGroupBackFromDelivered() {
    assertThat(OrderState.aggregate(List.of(DELIVERED, SHIPPED))).isEqualTo(SHIPPED);
  }

  @Test
  void orderFollowsEarliestGroup() {
    assertThat(OrderState.aggregate(List.of(SHIPPED, PAID))).isEqualTo(PAID);
  }

  @Test
  void fullyReturnedOrderIsRefunded() {
    assertThat(OrderState.aggregate(List.of(REFUNDED))).isEqualTo(REFUNDED);
    assertThat(OrderState.aggregate(List.of(REFUNDED, REFUNDED))).isEqualTo(REFUNDED);
  }

  @Test
  void partlyReturnedOrderFollowsItsLiveGroups() {
    assertThat(OrderState.aggregate(List.of(REFUNDED, DELIVERED))).isEqualTo(DELIVERED);
  }
}
