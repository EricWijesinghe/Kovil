package com.kovil.order.api;

import com.kovil.shared.ratelimit.RateRule;
import java.time.Duration;

/** Per-buyer request budgets for the money endpoints, enforced through the shared RateLimiter. */
public final class OrderRateLimits {

  /** Placing an order reserves stock: a tight budget per buyer. */
  public static final RateRule PLACE = new RateRule("order.place", 10, Duration.ofMinutes(1));

  /** Quotes run on every coupon or point change in the app, so they get a wider budget. */
  public static final RateRule PREVIEW = new RateRule("order.preview", 60, Duration.ofMinutes(1));

  private OrderRateLimits() {}
}
