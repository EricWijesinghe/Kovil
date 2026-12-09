package com.kovil.order.api;

import java.util.UUID;

/** Port for the shipping module: a seller group changed state, so the order aggregate follows. */
public interface OrderStatusApi {

  /** Recomputes the order status from its seller groups (earliest non-cancelled state). */
  void syncAggregate(UUID orderId);
}
