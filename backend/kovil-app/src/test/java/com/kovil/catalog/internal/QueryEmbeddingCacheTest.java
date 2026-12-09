package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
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

    assertThat(sent).containsExactly("[EMAIL] 후드");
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

  @Test
  void slowEmbeddingTimesOutToEmptyAndWarmsTheCacheForTheNextQuery() throws Exception {
    CountDownLatch release = new CountDownLatch(1);
    QueryEmbeddingCache cache =
        new QueryEmbeddingCache(
            text -> {
              awaitQuietly(release);
              return Optional.of(new float[] {0.2f});
            });

    long start = System.nanoTime();
    assertThat(cache.vectorFor("hoodie")).isEmpty();
    assertThat(Duration.ofNanos(System.nanoTime() - start))
        .isLessThan(Duration.ofMillis(QueryEmbeddingCache.HARD_TIMEOUT.toMillis() * 4));

    release.countDown();
    Optional<float[]> warmed = Optional.empty();
    for (int i = 0; i < 50 && warmed.isEmpty(); i++) {
      warmed = cache.vectorFor("hoodie");
      Thread.sleep(20);
    }
    assertThat(warmed).isPresent();
  }

  @Test
  void saturatedEmbeddingPoolFallsBackToEmptyWithoutWaiting() {
    CountDownLatch release = new CountDownLatch(1);
    QueryEmbeddingCache cache =
        new QueryEmbeddingCache(
            text -> {
              awaitQuietly(release);
              return Optional.of(new float[] {0.3f});
            });
    for (int i = 0; i < QueryEmbeddingCache.MAX_IN_FLIGHT; i++) {
      cache.vectorFor("q" + i);
    }

    long start = System.nanoTime();
    assertThat(cache.vectorFor("overflow")).isEmpty();
    assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofMillis(50));
    release.countDown();
  }

  private static void awaitQuietly(CountDownLatch latch) {
    try {
      latch.await();
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
    }
  }
}
