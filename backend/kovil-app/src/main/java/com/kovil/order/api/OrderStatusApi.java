package com.kovil.order.api;

import java.util.UUID;

/** Port for the shipping module: a seller group changed state, so the order aggregate follows. */
public interface OrderStatusApi {

  /** Recomputes the order status from its seller groups (earliest non-cancelled state). */
  void syncAggregate(UUID orderId);

  /**
   * Called by returns after a refund completes, in the caller's transaction. When every line of the
   * seller group is returned, the group becomes REFUNDED (no 구매확정, settlement fully reversed) and
   * the order is recomputed; a partial return leaves both statuses as they are.
   */
  void syncAfterReturn(UUID orderId, UUID sellerOrderId);

  /**
   * Takes the order row lock before a return refund touches payment and settlement, so the return
   * path locks in the same order as cancel and payment flows (orders first).
   */
  void lockForReturn(UUID orderId);
}
