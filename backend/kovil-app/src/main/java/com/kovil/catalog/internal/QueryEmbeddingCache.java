package com.kovil.catalog.internal;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.kovil.ai.api.PiiRedactor;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Query embeddings keyed by redacted text, bounded and TTL'd. Failures fall back to FTS. */
@Component
class QueryEmbeddingCache {

  static final long MAX_ENTRIES = 10_000L;
  static final Duration TTL = Duration.ofHours(1);

  private static final Logger LOG = LoggerFactory.getLogger(QueryEmbeddingCache.class);

  private final QueryEmbedder embedder;
  private final LoadingCache<String, Optional<float[]>> cache;

  QueryEmbeddingCache(QueryEmbedder embedder) {
    this.embedder = embedder;
    this.cache =
        Caffeine.newBuilder().maximumSize(MAX_ENTRIES).expireAfterWrite(TTL).build(embedder::embed);
  }

  /** Empty when embedding is unavailable or fails; exceptions are logged and never cached. */
  Optional<float[]> vectorFor(String query) {
    String key = PiiRedactor.redact(query);
    try {
      return cache.get(key);
    } catch (RuntimeException ex) {
      LOG.warn("query embedding failed, using FTS only", ex);
      return Optional.empty();
    }
  }
}
