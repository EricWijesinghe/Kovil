package com.kovil.order.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;

/**
 * Order and seller-group lifecycle (03 §9.4). The fulfilment chain is ordered by declaration: an
 * order's aggregate state is the earliest state among its seller groups.
 */
public enum OrderState {
  PENDING_PAYMENT,
  PAID,
  PREPARING,
  SHIPPED,
  DELIVERED,
  PURCHASE_CONFIRMED,
  CANCELLED,
  REFUNDED;

  private static final Map<OrderState, Set<OrderState>> NEXT = new EnumMap<>(OrderState.class);

  static {
    NEXT.put(PENDING_PAYMENT, EnumSet.of(PAID, CANCELLED));
    NEXT.put(PAID, EnumSet.of(PREPARING, CANCELLED));
    NEXT.put(PREPARING, EnumSet.of(SHIPPED, CANCELLED));
    NEXT.put(SHIPPED, EnumSet.of(DELIVERED));
    // REFUNDED after delivery: every line of the group came back through a completed return.
    NEXT.put(DELIVERED, EnumSet.of(PURCHASE_CONFIRMED, REFUNDED));
    NEXT.put(PURCHASE_CONFIRMED, EnumSet.of(REFUNDED));
    NEXT.put(CANCELLED, EnumSet.of(REFUNDED));
    NEXT.put(REFUNDED, EnumSet.noneOf(OrderState.class));
  }

  public boolean canMoveTo(OrderState next) {
    return NEXT.get(this).contains(next);
  }

  /** Returns {@code next} when the move is allowed; otherwise 409 ORDER_STATE_CONFLICT. */
  public OrderState moveTo(OrderState next) {
    if (!canMoveTo(next)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.ORDER_STATE_CONFLICT,
          "Order cannot move from " + this + " to " + next);
    }
    return next;
  }

  /**
   * Earliest fulfilment state across seller groups; cancelled and refunded groups are skipped. With
   * no live group left: REFUNDED when every group was refunded (full return), else CANCELLED.
   */
  public static OrderState aggregate(Collection<OrderState> groups) {
    return groups.stream()
        .filter(s -> s != CANCELLED && s != REFUNDED)
        .min(java.util.Comparator.naturalOrder())
        .orElse(
            !groups.isEmpty() && groups.stream().allMatch(s -> s == REFUNDED)
                ? REFUNDED
                : CANCELLED);
  }

  /** Still cancellable by the buyer: nothing has left a warehouse. */
  public boolean beforeShipment() {
    return this == PENDING_PAYMENT || this == PAID || this == PREPARING;
  }
}
