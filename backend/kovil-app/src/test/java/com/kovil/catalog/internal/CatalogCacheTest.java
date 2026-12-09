package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.CatalogDtos.CategoryList;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.json.JsonMapper;

class CatalogCacheTest {

  private static final UUID PRODUCT = UUID.fromString("00000000-0000-7000-8000-000000000001");
  private static final CategoryList TREE = new CategoryList(List.of());
  private static final String TREE_KEY = "kovil:catalog:categories:ko";

  private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

  @SuppressWarnings("unchecked")
  private final ValueOperations<String, String> values = mock(ValueOperations.class);

  CatalogCacheTest() {
    when(redis.opsForValue()).thenReturn(values);
  }

  @Test
  void disabledCacheAlwaysLoadsAndNeverTouchesValkey() {
    CatalogCache cache = new CatalogCache(redis, false);

    CategoryList out = cache.categories("ko", () -> TREE);

    assertThat(out).isSameAs(TREE);
    verifyNoInteractions(redis);
  }

  @Test
  void hitReturnsStoredValueWithoutLoading() {
    when(values.get(TREE_KEY)).thenReturn(JsonMapper.shared().writeValueAsString(TREE));
    AtomicInteger loads = new AtomicInteger();

    CategoryList out =
        new CatalogCache(redis, true)
            .categories(
                "ko",
                () -> {
                  loads.incrementAndGet();
                  return TREE;
                });

    assertThat(out).isEqualTo(TREE);
    assertThat(loads).hasValue(0);
  }

  @Test
  void missLoadsOnceAndStoresWithTtl() {
    when(values.get(TREE_KEY)).thenReturn(null);

    CategoryList out = new CatalogCache(redis, true).categories("ko", () -> TREE);

    assertThat(out).isSameAs(TREE);
    verify(values)
        .set(
            eq(TREE_KEY),
            eq(JsonMapper.shared().writeValueAsString(TREE)),
            eq(Duration.ofMinutes(5)));
  }

  @Test
  void uncachedLanguageBypassesValkey() {
    CategoryList out = new CatalogCache(redis, true).categories("ja", () -> TREE);

    assertThat(out).isSameAs(TREE);
    verifyNoInteractions(redis);
  }

  @Test
  void valkeyReadFailureFallsBackToLoader() {
    when(values.get(anyString())).thenThrow(new IllegalStateException("connection refused"));

    CategoryList out = new CatalogCache(redis, true).categories("ko", () -> TREE);

    assertThat(out).isSameAs(TREE);
  }

  @Test
  void valkeyWriteFailureStillReturnsLoadedValue() {
    when(values.get(anyString())).thenReturn(null);
    org.mockito.Mockito.doThrow(new IllegalStateException("timeout"))
        .when(values)
        .set(anyString(), anyString(), any(Duration.class));

    assertThat(new CatalogCache(redis, true).categories("ko", () -> TREE)).isSameAs(TREE);
  }

  @Test
  void loaderFailureIsNotCached() {
    when(values.get(anyString())).thenReturn(null);
    CatalogCache cache = new CatalogCache(redis, true);

    assertThatThrownBy(
            () ->
                cache.categories(
                    "ko",
                    () -> {
                      throw new IllegalStateException("db down");
                    }))
        .isInstanceOf(IllegalStateException.class);
    verify(values, never()).set(anyString(), anyString(), any(Duration.class));
  }

  @Test
  @SuppressWarnings("unchecked")
  void evictProductUnlinksDetailForEveryCachedLanguage() {
    ArgumentCaptor<Collection<String>> keys = ArgumentCaptor.forClass(Collection.class);

    new CatalogCache(redis, true).evictProduct(PRODUCT);

    verify(redis).unlink(keys.capture());
    assertThat(keys.getValue())
        .containsExactlyInAnyOrder(
            "kovil:catalog:product:detail:" + PRODUCT + ":ko",
            "kovil:catalog:product:detail:" + PRODUCT + ":en");
  }

  @Test
  void evictFailureDoesNotThrow() {
    org.mockito.Mockito.doThrow(new IllegalStateException("timeout"))
        .when(redis)
        .unlink(anyCollection());

    new CatalogCache(redis, true).evictProduct(PRODUCT);
  }

  @Test
  void disabledEvictionSkipsValkey() {
    new CatalogCache(redis, false).evictProduct(PRODUCT);

    verifyNoInteractions(redis);
  }
}
