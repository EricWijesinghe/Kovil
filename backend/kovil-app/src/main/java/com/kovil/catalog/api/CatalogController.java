package com.kovil.catalog.api;

import com.kovil.catalog.api.CatalogDtos.CategoryList;
import com.kovil.catalog.api.CatalogDtos.ListRequest;
import com.kovil.catalog.api.CatalogDtos.ProductDetail;
import com.kovil.catalog.api.CatalogDtos.ProductListPage;
import com.kovil.catalog.internal.CatalogQueryService;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public catalog (openapi security: []). LIVE products only. */
@RestController
@RequestMapping("/v1")
public class CatalogController {

  private final CatalogQueryService service;

  public CatalogController(CatalogQueryService service) {
    this.service = service;
  }

  @GetMapping("/categories")
  @PreAuthorize("permitAll()")
  public CategoryList categories(@RequestParam(required = false) String lang) {
    return service.categories(lang);
  }

  @GetMapping("/products")
  @PreAuthorize("permitAll()")
  public ProductListPage products(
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
    return service.list(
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
  }

  @GetMapping("/categories/{slug}/products")
  @PreAuthorize("permitAll()")
  public ProductListPage byCategory(
      @PathVariable String slug,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit,
      @RequestParam(required = false) String lang) {
    return service.byCategory(
        slug, new ListRequest(null, null, null, null, null, null, null, cursor, limit, lang));
  }

  @GetMapping("/products/{id}")
  @PreAuthorize("permitAll()")
  public ProductDetail product(@PathVariable UUID id, @RequestParam(required = false) String lang) {
    return service.detail(id, lang);
  }
}
