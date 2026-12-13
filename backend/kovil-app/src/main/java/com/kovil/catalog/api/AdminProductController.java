package com.kovil.catalog.api;

import com.kovil.catalog.api.CatalogDtos.ApproveRequest;
import com.kovil.catalog.api.CatalogDtos.CategoryOverrideRequest;
import com.kovil.catalog.api.CatalogDtos.RejectRequest;
import com.kovil.catalog.api.CatalogDtos.ReviewDetail;
import com.kovil.catalog.api.CatalogDtos.ReviewItem;
import com.kovil.catalog.api.CatalogDtos.ReviewTabCounts;
import com.kovil.catalog.api.CatalogDtos.TakedownRequest;
import com.kovil.catalog.internal.ProductCategoryReviewService;
import com.kovil.catalog.internal.ProductReviewService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Staff product review. Approve needs the current version (optimistic lock). */
@RestController
@RequestMapping("/v1/admin/products")
public class AdminProductController {

  private static final String REVIEW = "hasAuthority('" + CatalogPermissions.PRODUCT_REVIEW + "')";

  private final ProductReviewService service;
  private final ProductCategoryReviewService categoryService;

  public AdminProductController(
      ProductReviewService service, ProductCategoryReviewService categoryService) {
    this.service = service;
    this.categoryService = categoryService;
  }

  /** Tab counts for the day's review screen (registered, edited, reported). */
  @GetMapping("/review/counts")
  @PreAuthorize(REVIEW)
  public ReviewTabCounts reviewCounts(@RequestParam(required = false) LocalDate day) {
    return service.counts(day);
  }

  @GetMapping("/review")
  @PreAuthorize(REVIEW)
  public CursorPage<ReviewItem> queue(
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit,
      @RequestParam(required = false) LocalDate day,
      @RequestParam(defaultValue = "false") boolean edited,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) UUID seller) {
    return service.queue(cursor, Limit.clamp(limit), day, edited, category, seller);
  }

  /** Products registered on a Seoul day (default today). Any review state except drafts. */
  @GetMapping("/registered")
  @PreAuthorize(REVIEW)
  public CursorPage<ReviewItem> registered(
      @RequestParam(required = false) LocalDate date,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.registeredOn(date, cursor, Limit.clamp(limit));
  }

  @GetMapping("/{id}")
  @PreAuthorize(REVIEW)
  public ReviewDetail detail(@PathVariable UUID id) {
    return service.detail(id);
  }

  @PostMapping("/{id}/approve")
  @PreAuthorize(REVIEW)
  public ReviewDetail approve(
      @PathVariable UUID id,
      @RequestBody(required = false) ApproveRequest body,
      Authentication authentication) {
    return service.approve(id, Actor.from(authentication).userId(), body);
  }

  @PutMapping("/{id}/category")
  @PreAuthorize(REVIEW)
  public ReviewDetail overrideCategory(
      @PathVariable UUID id,
      @RequestBody(required = false) CategoryOverrideRequest body,
      Authentication authentication) {
    UUID categoryId = body == null ? null : body.categoryId();
    return categoryService.overrideCategory(id, Actor.from(authentication).userId(), categoryId);
  }

  /**
   * Takes a live product down with a coded reason; the seller sees it on the deleted-product
   * screen.
   */
  @PostMapping("/{id}/takedown")
  @PreAuthorize(REVIEW)
  public ReviewDetail takeDown(
      @PathVariable UUID id, @RequestBody TakedownRequest body, Authentication authentication) {
    return service.takeDown(id, Actor.from(authentication).userId(), body);
  }

  @PostMapping("/{id}/reject")
  @PreAuthorize(REVIEW)
  public ReviewDetail reject(
      @PathVariable UUID id, @RequestBody RejectRequest body, Authentication authentication) {
    String reason = body == null ? null : body.reason();
    return service.reject(id, Actor.from(authentication).userId(), reason);
  }
}
