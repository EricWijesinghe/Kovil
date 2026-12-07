package com.kovil.auth.internal;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.kovil.shared.ratelimit.RateLimitExceededException;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Exponential wait between OTP sends to one destination: 30s, 60s, 120s ... capped at 1h. The wait
 * depends only on send history, never on whether an account exists. Same in-memory caveat as the
 * rate limiter. shortcut: per-instance state, move to shared storage before running N replicas.
 */
@Component
final class OtpSendBackoff {

  static final String RULE = "auth.otpBackoff";
  static final Duration BASE = Duration.ofSeconds(30);
  static final Duration MAX = Duration.ofHours(1);
  static final Duration MEMORY = Duration.ofDays(1);
  private static final long MAX_SIZE = 100_000L;
  private static final int MAX_EXPONENT = 16;
  private static final long MILLIS_PER_SECOND = 1_000L;

  private final Cache<String, Send> sends =
      Caffeine.newBuilder().maximumSize(MAX_SIZE).expireAfterWrite(MEMORY).build();

  record Send(int count, Instant lastSent) {}

  /** Records a send for {@code bidx} or throws when the destination is still inside its wait. */
  void checkAndRecord(String bidx, Instant now) {
    sends.asMap().compute(bidx, (key, prev) -> next(prev, now));
  }

  static Send next(Send prev, Instant now) {
    if (prev == null) {
      return new Send(1, now);
    }
    Instant allowedAt = prev.lastSent().plus(waitAfter(prev.count()));
    if (now.isBefore(allowedAt)) {
      long millis = Duration.between(now, allowedAt).toMillis();
      throw new RateLimitExceededException(RULE, Math.ceilDiv(millis, MILLIS_PER_SECOND));
    }
    return new Send(prev.count() + 1, now);
  }

  /** Wait required after {@code sendCount} sends: BASE * 2^(sendCount-1), capped at MAX. */
  static Duration waitAfter(int sendCount) {
    int exponent = Math.min(sendCount - 1, MAX_EXPONENT);
    Duration wait = BASE.multipliedBy(1L << exponent);
    return wait.compareTo(MAX) > 0 ? MAX : wait;
  }
}
