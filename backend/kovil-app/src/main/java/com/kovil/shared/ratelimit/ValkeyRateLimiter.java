package com.kovil.shared.ratelimit;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/**
 * Token bucket in Valkey, shared by every task. Off unless kovil.scale.valkey.enabled. When Valkey
 * errors, the request is judged by the local Bucket4j bucket, so the limit never disappears; the
 * local limit is per task, which is the pre-Valkey behaviour.
 */
@Component
@Primary
public final class ValkeyRateLimiter implements RateLimiter {

  /** Runs the bucket script for one key; returns 0 when allowed, else milliseconds to wait. */
  @FunctionalInterface
  interface BucketScript {
    Long take(String key, long capacity, long windowMillis);
  }

  static final String KEY_PREFIX = "kovil:rl:";

  private static final Logger LOG = LoggerFactory.getLogger(ValkeyRateLimiter.class);
  private static final long MILLIS_PER_SECOND = 1_000L;
  private static final DefaultRedisScript<Long> TAKE_TOKEN =
      new DefaultRedisScript<>(
          """
          local capacity = tonumber(ARGV[1])
          local window = tonumber(ARGV[2])
          local t = redis.call('TIME')
          local now = tonumber(t[1]) * 1000 + math.floor(tonumber(t[2]) / 1000)
          local state = redis.call('HMGET', KEYS[1], 'tokens', 'ts')
          local tokens = tonumber(state[1]) or capacity
          local ts = tonumber(state[2]) or now
          tokens = math.min(capacity, tokens + math.max(0, now - ts) * capacity / window)
          local retry = 0
          if tokens >= 1 then
            tokens = tokens - 1
          else
            retry = math.ceil((1 - tokens) * window / capacity)
          end
          redis.call('HSET', KEYS[1], 'tokens', tokens, 'ts', now)
          redis.call('PEXPIRE', KEYS[1], window)
          return retry
          """,
          Long.class);

  private final BucketScript script;
  private final RateLimiter local;
  private final boolean enabled;

  @Autowired
  public ValkeyRateLimiter(
      StringRedisTemplate redis,
      Bucket4jRateLimiter local,
      @Value("${kovil.scale.valkey.enabled:false}") boolean enabled) {
    this(bucketScript(redis), local, enabled);
  }

  ValkeyRateLimiter(BucketScript script, RateLimiter local, boolean enabled) {
    this.script = script;
    this.local = local;
    this.enabled = enabled;
  }

  @Override
  public void consume(String key, RateRule rule) {
    if (!enabled) {
      local.consume(key, rule);
      return;
    }
    Long retryMillis = take(key, rule);
    if (retryMillis == null) {
      local.consume(key, rule);
    } else if (retryMillis > 0L) {
      throw new RateLimitExceededException(rule.name(), retryAfterSeconds(retryMillis));
    }
  }

  /** Returns the script reply, or null when Valkey failed or replied with nothing usable. */
  private Long take(String key, RateRule rule) {
    try {
      Long retryMillis =
          script.take(
              KEY_PREFIX + rule.name() + '|' + key, rule.capacity(), rule.window().toMillis());
      if (retryMillis == null) {
        LOG.warn(
            "Valkey rate limit returned no reply for rule {}; using local bucket", rule.name());
      }
      return retryMillis;
    } catch (RuntimeException failed) {
      LOG.warn("Valkey rate limit failed for rule {}; using local bucket", rule.name(), failed);
      return null;
    }
  }

  static long retryAfterSeconds(long retryMillis) {
    return Math.max(1L, (retryMillis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND);
  }

  private static BucketScript bucketScript(StringRedisTemplate redis) {
    return (key, capacity, windowMillis) ->
        redis.execute(
            TAKE_TOKEN, List.of(key), String.valueOf(capacity), String.valueOf(windowMillis));
  }
}
