package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.api.OrderDtos.Order;
import com.kovil.order.api.OrderDtos.OrderItem;
import com.kovil.order.api.OrderDtos.SellerOrder;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderStatementRendererTest {

  @Test
  void rendersTotalsAndEscapesProductText() {
    OrderItem item =
        new OrderItem(
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            "<script>alert(1)</script>",
            "M",
            "Black",
            2,
            15_000L,
            30_000L);
    SellerOrder seller =
        new SellerOrder(UUID.randomUUID(), "DELIVERED", 30_000L, List.of(item), null, null);
    Order order =
        new Order(
            UUID.randomUUID(),
            "KV-1",
            "DELIVERED",
            30_000L,
            0L,
            3_000L,
            33_000L,
            Instant.EPOCH,
            Instant.EPOCH,
            List.of(seller),
            null,
            null);

    String html = OrderStatementRenderer.render(order);

    assertThat(html).contains("거래명세서").contains("33,000원").contains("KV-1");
    assertThat(html).doesNotContain("<script>alert(1)</script>");
    assertThat(html).contains("&lt;script&gt;alert(1)&lt;/script&gt;");
  }

  @Test
  void cancelledOrderCarriesCancellationCertificate() {
    OrderItem item =
        new OrderItem(
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            "Coat",
            "M",
            "Black",
            1,
            30_000L,
            30_000L);
    SellerOrder seller =
        new SellerOrder(UUID.randomUUID(), "CANCELLED", 30_000L, List.of(item), null, null);
    Order order =
        new Order(
            UUID.randomUUID(),
            "KV-2",
            "CANCELLED",
            30_000L,
            0L,
            0L,
            30_000L,
            Instant.EPOCH,
            Instant.EPOCH,
            List.of(seller),
            "CHANGE_OF_MIND",
            Instant.parse("2026-12-08T05:51:00Z"));

    String html = OrderStatementRenderer.render(order);

    assertThat(html)
        .contains("취소 확인서")
        .contains("2026-12-08T05:51:00Z")
        .contains("CHANGE_OF_MIND")
        .contains("30,000원");
  }

  @Test
  void paidOrderHasNoCancellationCertificate() {
    Order order =
        new Order(
            UUID.randomUUID(),
            "KV-3",
            "PAID",
            0L,
            0L,
            0L,
            0L,
            Instant.EPOCH,
            Instant.EPOCH,
            List.of(),
            null,
            null);

    assertThat(OrderStatementRenderer.render(order)).doesNotContain("취소 확인서");
  }
}
