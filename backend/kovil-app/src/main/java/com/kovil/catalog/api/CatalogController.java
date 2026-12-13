package com.kovil.catalog.api;

import com.kovil.catalog.api.CatalogDtos.CategoryList;
import com.kovil.catalog.api.CatalogDtos.ListRequest;
import com.kovil.catalog.api.CatalogDtos.ProductDetail;
import com.kovil.catalog.api.CatalogDtos.ProductListPage;
import com.kovil.catalog.api.CatalogDtos.SizeConversionRow;
import com.kovil.catalog.internal.CatalogQueryService;
import com.kovil.catalog.internal.SizeConversion;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

/** Public catalog (openapi security: []). LIVE products only. */
@RestController
@RequestMapping("/v1")
public class CatalogController {

  private final CatalogQueryService service;

  public CatalogController(CatalogQueryService service) {
    this.service = service;
  }

  /**
   * Korean size to US/EU/UK/JP reference sizes for one table (tops, bottoms, shoes, underwear), for
   * the seller preview and the size chart. Unknown tables are 404.
   */
  @GetMapping("/size-conversions/{kind}")
  @PreAuthorize("permitAll()")
  public List<SizeConversionRow> sizeConversions(@PathVariable String kind) {
    return SizeConversion.SizeKind.fromPath(kind)
        .map(SizeConversion::rows)
        .orElseThrow(
            () ->
                new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Unknown size table"));
  }

  @GetMapping("/categories")
  @PreAuthorize("permitAll()")
  public ResponseEntity<CategoryList> categories(
      WebRequest request, @RequestParam(required = false) String lang) {
    return CatalogHttpCache.respond(request, CatalogHttpCache.CATEGORIES, service.categories(lang));
  }

  @GetMapping("/products")
  @PreAuthorize("permitAll()")
  public ResponseEntity<ProductListPage> products(
      WebRequest request,
      @RequestParam(required = false) UUID categoryId,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String fit,
      @RequestParam(required = false) String size,
      @RequestParam(required = false) String color,
      @RequestParam(required = false) Long minPriceKrw,
      @RequestParam(required = false) Long maxPriceKrw,
      @RequestParam(defaultValue = "false") boolean freeShipping,
      @RequestParam(defaultValue = "false") boolean facets,
      @RequestParam(defaultValue = "false") boolean exact,
      @RequestParam(required = false) String sort,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit,
      @RequestParam(required = false) String lang) {
    CacheControl cacheControl = CatalogHttpCache.listing(q, cursor, facets);
    ProductListPage page =
        service.list(
            new ListRequest(
                categoryId,
                q,
                fit,
                size,
                minPriceKrw,
                maxPriceKrw,
                sort,
                cursor,
                limit,
                lang,
                color,
                freeShipping,
                facets,
                exact));
    return CatalogHttpCache.respond(request, cacheControl, page);
  }

  @GetMapping("/categories/{slug}/products")
  @PreAuthorize("permitAll()")
  public ResponseEntity<ProductListPage> byCategory(
      WebRequest request,
      @PathVariable String slug,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit,
      @RequestParam(required = false) String lang) {
    ProductListPage page =
        service.byCategory(
            slug, new ListRequest(null, null, null, null, null, null, null, cursor, limit, lang));
    return CatalogHttpCache.respond(request, CatalogHttpCache.listing(null, cursor, false), page);
  }

  @GetMapping("/products/{id}")
  @PreAuthorize("permitAll()")
  public ResponseEntity<ProductDetail> product(
      WebRequest request, @PathVariable UUID id, @RequestParam(required = false) String lang) {
    return CatalogHttpCache.respond(request, CatalogHttpCache.DETAIL, service.detail(id, lang));
  }
}
