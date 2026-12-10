package com.kovil.catalog.api;

import com.kovil.catalog.api.CatalogDtos.ImageTranslation;
import com.kovil.catalog.api.CatalogDtos.TranslationPatch;
import com.kovil.catalog.api.CatalogDtos.TranslationView;
import com.kovil.catalog.internal.ProductTranslationSellerService;
import com.kovil.shared.security.Actor;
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

  private static final String WRITE = "hasAuthority('" + CatalogPermissions.PRODUCT_WRITE + "')";

  private final ProductTranslationSellerService service;

  public SellerTranslationController(ProductTranslationSellerService service) {
    this.service = service;
  }

  @GetMapping("/translations/{lang}")
  @PreAuthorize(WRITE)
  public TranslationView view(
      Authentication authentication, @PathVariable UUID id, @PathVariable String lang) {
    return service.view(Actor.from(authentication).userId(), id, lang);
  }

  /** Seller edit of the English title and description; blank reverts to the machine text. */
  @PatchMapping("/translations/{lang}")
  @PreAuthorize(WRITE)
  public TranslationView edit(
      Authentication authentication,
      @PathVariable UUID id,
      @PathVariable String lang,
      @RequestBody TranslationPatch patch) {
    return service.edit(Actor.from(authentication).userId(), id, lang, patch);
  }

  @GetMapping("/image-translations/{lang}")
  @PreAuthorize(WRITE)
  public List<ImageTranslation> images(
      Authentication authentication, @PathVariable UUID id, @PathVariable String lang) {
    return service.images(Actor.from(authentication).userId(), id, lang);
  }

  @PostMapping("/image-translations/{lang}/{imageId}/retranslate")
  @PreAuthorize(WRITE)
  public ImageTranslation retranslate(
      Authentication authentication,
      @PathVariable UUID id,
      @PathVariable String lang,
      @PathVariable long imageId) {
    return service.retranslate(Actor.from(authentication).userId(), id, imageId, lang);
  }

  /** Keeps the original image for this language ("do not translate"). */
  @PostMapping("/image-translations/{lang}/{imageId}/skip")
  @PreAuthorize(WRITE)
  public ImageTranslation skip(
      Authentication authentication,
      @PathVariable UUID id,
      @PathVariable String lang,
      @PathVariable long imageId) {
    return service.skip(Actor.from(authentication).userId(), id, imageId, lang);
  }
}
