package com.kovil.shared.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import java.time.Duration;
import org.springframework.stereotype.Component;

/**
 * Bucket4j buckets held in a bounded Caffeine cache. Buckets are per instance: with N app replicas
 * the effective limit is N times the rule. shortcut: in-memory buckets, move to a shared Bucket4j
 * backend (Redis or Postgres) before running more than one replica.
 */
@Component
public final class Bucket4jRateLimiter implements RateLimiter {

  private static final long MAX_KEYS = 100_000L;
  private static final Duration IDLE_EVICTION = Duration.ofHours(1);
  private static final long NANOS_PER_SECOND = 1_000_000_000L;

  private final Cache<String, Bucket> buckets =
      Caffeine.newBuilder().maximumSize(MAX_KEYS).expireAfterAccess(IDLE_EVICTION).build();

  @Override
  public void consume(String key, RateRule rule) {
    Bucket bucket = buckets.get(rule.name() + '|' + key, k -> newBucket(rule));
    ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
    if (!probe.isConsumed()) {
      throw new RateLimitExceededException(rule.name(), retryAfterSeconds(probe));
    }
  }

  static Bucket newBucket(RateRule rule) {
    Bandwidth limit =
        Bandwidth.builder()
            .capacity(rule.capacity())
            .refillIntervally(rule.capacity(), rule.window())
            .build();
    return Bucket.builder().addLimit(limit).build();
  }

  static long retryAfterSeconds(ConsumptionProbe probe) {
    long nanos = probe.getNanosToWaitForRefill();
    return Math.max(1L, (nanos + NANOS_PER_SECOND - 1) / NANOS_PER_SECOND);
  }
}
