package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.order.internal.SellerOrderListRepository.ListRow;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerOrderListServiceTest {

  // Thursday 2026-12-03 10:00 KST.
  private static final Instant PAID = Instant.parse("2026-12-03T01:00:00Z");

  private static ListRow row(OrderState status, String tracking, Instant paidAt, int days) {
    return new ListRow(
        new SellerOrderRow(
            UUID.randomUUID(),
            UUID.randomUUID(),
            7L,
            status,
            1000L,
            null,
            tracking,
            null,
            null,
            paidAt),
        "KV-1",
        paidAt,
        "카드",
        days);
  }

  @Test
  void dueDateUsesTheSellersBusinessDaysSkippingTheWeekend() {
    assertThat(SellerOrderListService.dispatchDue(row(OrderState.PAID, null, PAID, 2)))
        .isEqualTo(Instant.parse("2026-12-07T01:00:00Z"));
    assertThat(SellerOrderListService.dispatchDue(row(OrderState.PREPARING, null, PAID, 3)))
        .isEqualTo(Instant.parse("2026-12-08T01:00:00Z"));
  }

  @Test
  void noDueDateOnceAWaybillExistsOrForLaterStatuses() {
    assertThat(SellerOrderListService.dispatchDue(row(OrderState.PREPARING, "CJ1234", PAID, 2)))
        .isNull();
    assertThat(SellerOrderListService.dispatchDue(row(OrderState.SHIPPED, null, PAID, 2))).isNull();
    assertThat(SellerOrderListService.dispatchDue(row(OrderState.PAID, null, null, 2))).isNull();
  }
}
