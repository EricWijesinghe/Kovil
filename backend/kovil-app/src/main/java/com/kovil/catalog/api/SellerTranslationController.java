package com.kovil.catalog.api;

import static com.kovil.shared.security.Permissions.SELLER_PRODUCTS_WRITE;

import com.kovil.catalog.api.CatalogDtos.ImageTranslation;
import com.kovil.catalog.api.CatalogDtos.TranslationPatch;
import com.kovil.catalog.api.CatalogDtos.TranslationView;
import com.kovil.catalog.internal.ProductTranslationSellerService;
import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.rbac.api.SellerStaffGuards;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller translation review: product text per language and per-image translation status. */
@RestController
@RequestMapping("/v1/seller/products/{id}")
public class SellerTranslationController {

  private static final String WRITE =
      "hasAuthority('" + CatalogPermissions.PRODUCT_WRITE + "') or " + SellerStaffGuards.PRODUCTS;

  private final ProductTranslationSellerService service;
  private final SellerAccessGuard guard;

  public SellerTranslationController(
      ProductTranslationSellerService service, SellerAccessGuard guard) {
    this.service = service;
    this.guard = guard;
  }

  @GetMapping("/translations/{lang}")
  @PreAuthorize(WRITE)
  public TranslationView view(
      Authentication authentication, @PathVariable UUID id, @PathVariable String lang) {
    return service.view(guard.actingSeller(authentication, SELLER_PRODUCTS_WRITE), id, lang);
  }

  /** Seller edit of the English title and description; blank reverts to the machine text. */
  @PatchMapping("/translations/{lang}")
  @PreAuthorize(WRITE)
  public TranslationView edit(
      Authentication authentication,
      @PathVariable UUID id,
      @PathVariable String lang,
      @RequestBody TranslationPatch patch) {
    return service.edit(guard.actingSeller(authentication, SELLER_PRODUCTS_WRITE), id, lang, patch);
  }

  @GetMapping("/image-translations/{lang}")
  @PreAuthorize(WRITE)
  public List<ImageTranslation> images(
      Authentication authentication, @PathVariable UUID id, @PathVariable String lang) {
    return service.images(guard.actingSeller(authentication, SELLER_PRODUCTS_WRITE), id, lang);
  }

  @PostMapping("/image-translations/{lang}/{imageId}/retranslate")
  @PreAuthorize(WRITE)
  public ImageTranslation retranslate(
      Authentication authentication,
      @PathVariable UUID id,
      @PathVariable String lang,
      @PathVariable long imageId) {
    return service.retranslate(
        guard.actingSeller(authentication, SELLER_PRODUCTS_WRITE), id, imageId, lang);
  }

  /** Keeps the original image for this language ("do not translate"). */
  @PostMapping("/image-translations/{lang}/{imageId}/skip")
  @PreAuthorize(WRITE)
  public ImageTranslation skip(
      Authentication authentication,
      @PathVariable UUID id,
      @PathVariable String lang,
      @PathVariable long imageId) {
    return service.skip(
        guard.actingSeller(authentication, SELLER_PRODUCTS_WRITE), id, imageId, lang);
  }
}
