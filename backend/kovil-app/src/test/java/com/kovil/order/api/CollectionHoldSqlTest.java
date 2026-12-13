package com.kovil.order.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CollectionHoldSqlTest {

  @Test
  void holdsDeliveredWaybillsWithoutPickupUnlessReleased() {
    String sql = CollectionHoldSql.notHeld("so.id");

    assertThat(sql)
        .startsWith(" AND NOT (")
        .contains("hs.seller_order_id = so.id")
        .contains("hs.status = 'DELIVERED'")
        .contains("he.status IN ('IN_TRANSIT', 'OUT_FOR_DELIVERY')")
        .contains("hr.id = so.id AND hr.collection_hold_released_at IS NOT NULL");
  }

  @Test
  void acceptsABareColumn() {
    assertThat(CollectionHoldSql.notHeld("seller_order_id")).contains("= seller_order_id");
  }

  @Test
  void rejectsAnythingButAColumnReference() {
    assertThatThrownBy(() -> CollectionHoldSql.notHeld("so.id) OR (1=1"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> CollectionHoldSql.notHeld(null))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
