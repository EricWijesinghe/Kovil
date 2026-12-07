package com.kovil.shared.ratelimit;

/** Thrown when a bucket is empty. Mapped to 429 application/problem+json with Retry-After. */
public class RateLimitExceededException extends RuntimeException {

  private final long retryAfterSeconds;

  public RateLimitExceededException(String rule, long retryAfterSeconds) {
    super("Too many requests (" + rule + ")");
    this.retryAfterSeconds = retryAfterSeconds;
  }

  public long retryAfterSeconds() {
    return retryAfterSeconds;
  }
}
