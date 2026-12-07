package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class QueryEmbeddingCacheTest {

  @Test
  void embedsOncePerRedactedQueryAndSendsOnlyRedactedText() {
    List<String> sent = new ArrayList<>();
    QueryEmbeddingCache cache =
        new QueryEmbeddingCache(
            text -> {
              sent.add(text);
              return Optional.of(new float[] {0.1f});
            });

    cache.vectorFor("kim@example.com 후드");
    Optional<float[]> again = cache.vectorFor("kim@example.com 후드");

    assertThat(sent).containsExactly(QueryRedactor.MASK + " 후드");
    assertThat(again).isPresent();
  }

  @Test
  void embedderFailureFallsBackToEmptyAndIsNotCached() {
    int[] calls = {0};
    QueryEmbeddingCache cache =
        new QueryEmbeddingCache(
            text -> {
              calls[0]++;
              throw new IllegalStateException("bedrock throttled");
            });

    assertThat(cache.vectorFor("hoodie")).isEmpty();
    assertThat(cache.vectorFor("hoodie")).isEmpty();

    assertThat(calls[0]).isEqualTo(2);
  }
}
