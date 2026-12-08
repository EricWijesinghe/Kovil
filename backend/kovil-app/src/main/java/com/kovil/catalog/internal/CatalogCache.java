package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.CategoryList;
import com.kovil.catalog.api.CatalogDtos.ProductDetail;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Read-through Valkey cache for the category tree and product detail. Off unless
 * kovil.scale.valkey.enabled. Only languages in CACHED_LANGS are cached, so eviction can name every
 * key. A Valkey failure never fails a read: it falls back to the database. shortcut: stock is
 * inside the detail body, so stock changes are visible only after the 5 min TTL.
 */
@Component
class CatalogCache {

  static final Set<String> CACHED_LANGS = Set.of("ko", "en");
  static final Duration CATEGORIES_TTL = Duration.ofMinutes(5);
  static final Duration DETAIL_TTL = Duration.ofMinutes(5);

  private static final Logger LOG = LoggerFactory.getLogger(CatalogCache.class);
  private static final String CATEGORIES_KEY = "kovil:catalog:categories:";
  private static final String DETAIL_KEY = "kovil:catalog:product:detail:";

  private final StringRedisTemplate redis;
  private final boolean enabled;

  CatalogCache(
      StringRedisTemplate redis, @Value("${kovil.scale.valkey.enabled:false}") boolean enabled) {
    this.redis = redis;
    this.enabled = enabled;
  }

  CategoryList categories(String lang, Supplier<CategoryList> loader) {
    return readThrough(CATEGORIES_KEY + lang, lang, CategoryList.class, CATEGORIES_TTL, loader);
  }

  ProductDetail productDetail(UUID publicId, String lang, Supplier<ProductDetail> loader) {
    return readThrough(detailKey(publicId, lang), lang, ProductDetail.class, DETAIL_TTL, loader);
  }

  /** Called after a product change commits. Removes the detail for every cached language. */
  void evictProduct(UUID publicId) {
    if (!enabled) {
      return;
    }
    List<String> keys = CACHED_LANGS.stream().map(lang -> detailKey(publicId, lang)).toList();
    try {
      redis.unlink(keys);
    } catch (RuntimeException failed) {
      LOG.warn("Valkey evict failed for product {}; entry expires at TTL", publicId, failed);
    }
  }

  private <T> T readThrough(
      String key, String lang, Class<T> type, Duration ttl, Supplier<T> loader) {
    if (!enabled || !CACHED_LANGS.contains(lang)) {
      return loader.get();
    }
    T hit = fromCache(key, type);
    if (hit != null) {
      return hit;
    }
    T loaded = loader.get();
    toCache(key, loaded, ttl);
    return loaded;
  }

  private <T> T fromCache(String key, Class<T> type) {
    try {
      String json = redis.opsForValue().get(key);
      return json == null ? null : JsonMapper.shared().readValue(json, type);
    } catch (RuntimeException failed) {
      LOG.warn("Valkey read failed for {}; reading the database", key, failed);
      return null;
    }
  }

  private void toCache(String key, Object value, Duration ttl) {
    try {
      redis.opsForValue().set(key, JsonMapper.shared().writeValueAsString(value), ttl);
    } catch (RuntimeException failed) {
      LOG.warn("Valkey write failed for {}; response served uncached", key, failed);
    }
  }

  private static String detailKey(UUID publicId, String lang) {
    return DETAIL_KEY + publicId + ':' + lang;
  }
}
