package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderDtos.OrderItem;
import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.internal.OrderRows.LineRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.payment.api.PaymentApi;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** TG-B6: after a partial return the group keeps its status and the returned line shows it. */
class OrderViewsReturnedLineTest {

  private static final UUID ORDER = UUID.randomUUID();
  private static final UUID GROUP = UUID.randomUUID();

  private final OrderRepository repo = mock(OrderRepository.class);
  private final OrderViews views = new OrderViews(repo, mock(PaymentApi.class));

  @Test
  void fullyReturnedLineIsRefundedWhileTheGroupStaysDelivered() {
    when(repo.lines(ORDER)).thenReturn(List.of(line(2, 2), line(1, 0), line(3, 1)));

    SellerOrder group =
        views.sellerView(
            new SellerOrderRow(GROUP, ORDER, 9L, OrderState.DELIVERED, 1L, null, null, null, null));

    assertThat(group.status()).isEqualTo("DELIVERED");
    assertThat(group.items())
        .extracting(OrderItem::status)
        .containsExactly("REFUNDED", "DELIVERED", "DELIVERED");
    assertThat(group.items()).extracting(OrderItem::returnedQty).containsExactly(2, 0, 1);
  }

  private static LineRow line(int qty, int returnedQty) {
    return new LineRow(
        UUID.randomUUID(),
        GROUP,
        UUID.randomUUID(),
        UUID.randomUUID(),
        "Coat",
        "M",
        "Black",
        qty,
        10_000L,
        10_000L * qty,
        OrderState.DELIVERED,
        null,
        null,
        null,
        returnedQty);
  }
}
