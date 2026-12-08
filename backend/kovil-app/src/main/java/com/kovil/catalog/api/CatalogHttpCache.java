package com.kovil.catalog.api;

import com.kovil.shared.web.StrongEtag;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.context.request.WebRequest;
import tools.jackson.databind.json.JsonMapper;

/**
 * Cache headers for public catalog GETs. s-maxage is what the Cloudflare edge honours; personal or
 * faceted views are never stored. Every body carries a strong ETag so unchanged reads answer 304.
 */
final class CatalogHttpCache {

  static final CacheControl CATEGORIES =
      CacheControl.maxAge(Duration.ofSeconds(300))
          .staleWhileRevalidate(Duration.ofSeconds(600))
          .cachePublic();
  static final CacheControl DETAIL =
      CacheControl.maxAge(Duration.ofSeconds(60)).sMaxAge(Duration.ofSeconds(300)).cachePublic();
  static final CacheControl SEARCH = CacheControl.maxAge(Duration.ofSeconds(30)).cachePublic();
  static final CacheControl NO_STORE = CacheControl.noStore();

  private CatalogHttpCache() {}

  /** Text search and paging churn quickly: short TTL. Facets are computed per request: no store. */
  static CacheControl listing(String q, String cursor, boolean facets) {
    if (facets) {
      return NO_STORE;
    }
    return q != null || cursor != null ? SEARCH : DETAIL;
  }

  static <T> ResponseEntity<T> respond(WebRequest request, CacheControl cacheControl, T body) {
    String etag = StrongEtag.ofJson(JsonMapper.shared().writeValueAsString(body));
    if (request.checkNotModified(etag)) {
      return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
          .cacheControl(cacheControl)
          .eTag(etag)
          .build();
    }
    return ResponseEntity.ok().cacheControl(cacheControl).eTag(etag).body(body);
  }
}
