package com.kovil.catalog.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.ServletWebRequest;

class CatalogHttpCacheTest {

  @Test
  void facetedListingIsNeverStored() {
    assertThat(CatalogHttpCache.listing(null, null, true).getHeaderValue()).isEqualTo("no-store");
  }

  @Test
  void searchAndPagingUseShortTtl() {
    assertThat(CatalogHttpCache.listing("tee", null, false).getHeaderValue())
        .isEqualTo("max-age=30, public");
    assertThat(CatalogHttpCache.listing(null, "abc", false).getHeaderValue())
        .isEqualTo("max-age=30, public");
  }

  @Test
  void plainListingHonoursSharedMaxAge() {
    assertThat(CatalogHttpCache.listing(null, null, false).getHeaderValue())
        .contains("s-maxage=300", "max-age=60", "public");
  }

  @Test
  void categoriesAllowStaleWhileRevalidate() {
    assertThat(CatalogHttpCache.CATEGORIES.getHeaderValue())
        .contains("max-age=300", "stale-while-revalidate=600", "public");
  }

  @Test
  void bodyGetsStrongEtagAndSecondRequestGets304() {
    ServletWebRequest first =
        new ServletWebRequest(new MockHttpServletRequest(), new MockHttpServletResponse());
    ResponseEntity<List<String>> ok =
        CatalogHttpCache.respond(first, CatalogHttpCache.DETAIL, List.of("a"));
    String etag = ok.getHeaders().getETag();

    MockHttpServletRequest conditional = new MockHttpServletRequest();
    conditional.addHeader(HttpHeaders.IF_NONE_MATCH, etag);
    ResponseEntity<List<String>> notModified =
        CatalogHttpCache.respond(
            new ServletWebRequest(conditional, new MockHttpServletResponse()),
            CatalogHttpCache.DETAIL,
            List.of("a"));

    assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(etag).isNotNull().startsWith("\"");
    assertThat(notModified.getStatusCode()).isEqualTo(HttpStatus.NOT_MODIFIED);
    assertThat(notModified.getBody()).isNull();
  }
}
