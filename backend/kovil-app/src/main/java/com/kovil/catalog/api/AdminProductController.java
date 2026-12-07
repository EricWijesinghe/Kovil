package com.kovil.catalog.api;

import com.kovil.catalog.api.CatalogDtos.ApproveRequest;
import com.kovil.catalog.api.CatalogDtos.RejectRequest;
import com.kovil.catalog.api.CatalogDtos.ReviewDetail;
import com.kovil.catalog.api.CatalogDtos.ReviewItem;
import com.kovil.catalog.internal.ProductReviewService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

  public AdminProductController(ProductReviewService service) {
    this.service = service;
  }

  @GetMapping("/review")
  @PreAuthorize(REVIEW)
  public CursorPage<ReviewItem> queue(
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.queue(cursor, Limit.clamp(limit));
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

  @PostMapping("/{id}/reject")
  @PreAuthorize(REVIEW)
  public ReviewDetail reject(
      @PathVariable UUID id, @RequestBody RejectRequest body, Authentication authentication) {
    String reason = body == null ? null : body.reason();
    return service.reject(id, Actor.from(authentication).userId(), reason);
  }
}
