package com.kovil.catalog.internal;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.kovil.ai.api.PiiRedactor;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Query embeddings keyed by redacted text, bounded and TTL'd. The request waits at most
 * HARD_TIMEOUT; a slower load keeps running in the background and warms the cache for the next
 * query. Timeouts, saturation and failures fall back to FTS-only.
 */
@Component
class QueryEmbeddingCache {

  static final long MAX_ENTRIES = 10_000L;
  static final Duration TTL = Duration.ofHours(1);
  static final Duration HARD_TIMEOUT = Duration.ofMillis(150);
  // shortcut: fixed in-flight cap instead of a pool-sized limit, raise with embedding API quota
  static final int MAX_IN_FLIGHT = 32;

  private static final Logger LOG = LoggerFactory.getLogger(QueryEmbeddingCache.class);
  private static final ExecutorService LOADS = Executors.newVirtualThreadPerTaskExecutor();

  private final LoadingCache<String, Optional<float[]>> cache;
  private final Semaphore inFlight = new Semaphore(MAX_IN_FLIGHT);

  QueryEmbeddingCache(QueryEmbedder embedder) {
    this.cache =
        Caffeine.newBuilder().maximumSize(MAX_ENTRIES).expireAfterWrite(TTL).build(embedder::embed);
  }

  /** Empty when embedding is unavailable, slower than HARD_TIMEOUT, or fails. */
  Optional<float[]> vectorFor(String query) {
    String key = PiiRedactor.redact(query);
    if (!inFlight.tryAcquire()) {
      return Optional.empty();
    }
    CompletableFuture<Optional<float[]>> load;
    try {
      load = CompletableFuture.supplyAsync(() -> loadAndRelease(key), LOADS);
    } catch (RejectedExecutionException ex) {
      inFlight.release();
      return Optional.empty();
    }
    return await(load);
  }

  private Optional<float[]> loadAndRelease(String key) {
    try {
      return cache.get(key);
    } finally {
      inFlight.release();
    }
  }

  private Optional<float[]> await(CompletableFuture<Optional<float[]>> load) {
    try {
      return load.get(HARD_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
    } catch (TimeoutException ex) {
      LOG.debug("query embedding over {} ms, using FTS only", HARD_TIMEOUT.toMillis());
      return Optional.empty();
    } catch (ExecutionException | RuntimeException ex) {
      LOG.warn("query embedding failed, using FTS only", ex);
      return Optional.empty();
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      return Optional.empty();
    }
  }
}
