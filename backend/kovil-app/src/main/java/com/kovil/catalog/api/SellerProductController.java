package com.kovil.catalog.api;

import com.kovil.catalog.api.CatalogDtos.ColorOption;
import com.kovil.catalog.api.CatalogDtos.PricePatch;
import com.kovil.catalog.api.CatalogDtos.ProductDraft;
import com.kovil.catalog.api.CatalogDtos.ProductPatch;
import com.kovil.catalog.api.CatalogDtos.SellerProduct;
import com.kovil.catalog.api.CatalogDtos.StockPatch;
import com.kovil.catalog.api.CatalogDtos.TranslationPatch;
import com.kovil.catalog.internal.ProductSellerService;
import com.kovil.catalog.internal.ProductTranslationService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Seller product CRUD and submit. Every call is scoped to the caller's own rows (404 otherwise).
 */
@RestController
@RequestMapping("/v1/seller/products")
public class SellerProductController {

  private static final String WRITE = "hasAuthority('" + CatalogPermissions.PRODUCT_WRITE + "')";

  private final ProductSellerService service;

  public SellerProductController(ProductSellerService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(WRITE)
  public CursorPage<SellerProduct> list(
      Authentication authentication,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.list(Actor.from(authentication).userId(), cursor, Limit.clamp(limit));
  }

  @PostMapping
  @PreAuthorize(WRITE)
  public ResponseEntity<SellerProduct> create(
      Authentication authentication, @RequestBody ProductDraft draft) {
    SellerProduct created = service.create(Actor.from(authentication).userId(), draft);
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @GetMapping("/{id}")
  @PreAuthorize(WRITE)
  public SellerProduct get(Authentication authentication, @PathVariable UUID id) {
    return service.get(Actor.from(authentication).userId(), id);
  }

  /** Only DRAFT or REJECTED may be edited; LIVE edits go through review. */
  @PatchMapping("/{id}")
  @PreAuthorize(WRITE)
  public SellerProduct update(
      Authentication authentication, @PathVariable UUID id, @RequestBody ProductPatch patch) {
    return service.update(Actor.from(authentication).userId(), id, patch);
  }

  /** Only DRAFT may be deleted. */
  @DeleteMapping("/{id}")
  @PreAuthorize(WRITE)
  public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
    service.delete(Actor.from(authentication).userId(), id);
    return ResponseEntity.noContent().build();
  }

  /** Price and compare-at on DRAFT, REJECTED, LIVE or PAUSED products. */
  @PatchMapping("/{id}/price")
  @PreAuthorize(WRITE)
  public SellerProduct updatePrice(
      Authentication authentication, @PathVariable UUID id, @RequestBody PricePatch patch) {
    return service.updatePrice(Actor.from(authentication).userId(), id, patch);
  }

  /** Per-option stock on DRAFT, REJECTED, LIVE or PAUSED products. */
  @PatchMapping("/{id}/stock")
  @PreAuthorize(WRITE)
  public SellerProduct updateStock(
      Authentication authentication, @PathVariable UUID id, @RequestBody StockPatch patch) {
    return service.updateStock(Actor.from(authentication).userId(), id, patch);
  }

  /** LIVE to PAUSED: hides the product from buyers without touching stock. */
  @PostMapping("/{id}/stop-sale")
  @PreAuthorize(WRITE)
  public SellerProduct stopSale(Authentication authentication, @PathVariable UUID id) {
    return service.stopSale(Actor.from(authentication).userId(), id);
  }

  /** PAUSED to LIVE. */
  @PostMapping("/{id}/resume-sale")
  @PreAuthorize(WRITE)
  public SellerProduct resumeSale(Authentication authentication, @PathVariable UUID id) {
    return service.resumeSale(Actor.from(authentication).userId(), id);
  }

  /** DRAFT or REJECTED to PENDING_REVIEW. */
  @PostMapping("/{id}/submit")
  @PreAuthorize(WRITE)
  public SellerProduct submit(Authentication authentication, @PathVariable UUID id) {
    return service.submit(Actor.from(authentication).userId(), id);
  }

  @GetMapping("/color-standards")
  @PreAuthorize(WRITE)
  public List<ColorOption> colorStandards() {
    return service.colorStandards();
  }

  /** Stored English title and description with the seller-edit flag. */
  @GetMapping("/{id}/translations")
  @PreAuthorize(WRITE)
  public ProductTranslationService.TextView translations(
      Authentication authentication, @PathVariable UUID id) {
    return service.translationText(Actor.from(authentication).userId(), id);
  }

  /** The seller's edited title wins over the machine translation from now on. */
  @PatchMapping("/{id}/translations/{lang}")
  @PreAuthorize(WRITE)
  public ProductTranslationService.TextView editTitle(
      Authentication authentication,
      @PathVariable UUID id,
      @PathVariable String lang,
      @RequestBody TranslationPatch patch) {
    return service.editTitle(
        Actor.from(authentication).userId(), id, lang, patch == null ? null : patch.title());
  }

  @GetMapping("/{id}/images")
  @PreAuthorize(WRITE)
  public List<ProductTranslationService.ImageTranslation> images(
      Authentication authentication, @PathVariable UUID id) {
    return service.imageTranslations(Actor.from(authentication).userId(), id);
  }

  /** Re-translates one image in place of the stored result. */
  @PostMapping("/{id}/images/{position}/retranslate")
  @PreAuthorize(WRITE)
  public ProductTranslationService.ImageTranslation retranslate(
      Authentication authentication, @PathVariable UUID id, @PathVariable int position) {
    return service.retranslateImage(Actor.from(authentication).userId(), id, position);
  }

  /** "번역 안 함": the buyer sees the original image for this position. */
  @DeleteMapping("/{id}/images/{position}/translation")
  @PreAuthorize(WRITE)
  public ResponseEntity<Void> skipImage(
      Authentication authentication, @PathVariable UUID id, @PathVariable int position) {
    service.skipImage(Actor.from(authentication).userId(), id, position);
    return ResponseEntity.noContent().build();
  }
}
