package com.kovil.shared.ratelimit;

/** Port: consumes one token for {@code key} under {@code rule} or throws. */
public interface RateLimiter {

  /**
   * @throws RateLimitExceededException when the bucket for this key is empty
   */
  void consume(String key, RateRule rule);
}
