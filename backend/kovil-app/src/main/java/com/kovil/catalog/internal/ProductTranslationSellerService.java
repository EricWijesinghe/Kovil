package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ImageTranslation;
import com.kovil.catalog.api.CatalogDtos.TranslationPatch;
import com.kovil.catalog.api.CatalogDtos.TranslationView;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seller side of the translation review (s-reg-4 images, s-reg-5 product text). Every call checks
 * the product belongs to the caller; a foreign or unknown id is 404.
 */
@Service
public class ProductTranslationSellerService {

  private final ProductRepository products;
  private final ProductTranslationService translations;

  public ProductTranslationSellerService(
      ProductRepository products, ProductTranslationService translations) {
    this.products = products;
    this.translations = translations;
  }

  @Transactional(readOnly = true)
  public TranslationView view(long sellerUserId, UUID publicId, String lang) {
    return translations.view(ownedId(publicId, sellerUserId), requireLang(lang));
  }

  /** Blank title or description clears the seller edit, so the machine text shows again. */
  @Transactional
  public TranslationView edit(
      long sellerUserId, UUID publicId, String lang, TranslationPatch patch) {
    long id = ownedId(publicId, sellerUserId);
    String target = requireLang(lang);
    if (patch == null) {
      throw CatalogErrors.invalid("body required");
    }
    if (patch.title() != null) {
      translations.saveEdit(
          id, target, "title", editText(patch.title(), ProductDraftValidator.MAX_TITLE, "title"));
    }
    if (patch.description() != null) {
      translations.saveEdit(
          id,
          target,
          "description",
          editText(patch.description(), ProductDraftValidator.MAX_DESCRIPTION, "description"));
    }
    return translations.view(id, target);
  }

  @Transactional(readOnly = true)
  public List<ImageTranslation> images(long sellerUserId, UUID publicId, String lang) {
    return translations.imageViews(ownedId(publicId, sellerUserId), requireLang(lang));
  }

  @Transactional
  public ImageTranslation retranslate(long sellerUserId, UUID publicId, long imageId, String lang) {
    return translations.retranslateImage(
        ownedId(publicId, sellerUserId), imageId, requireLang(lang));
  }

  @Transactional
  public ImageTranslation skip(long sellerUserId, UUID publicId, long imageId, String lang) {
    return translations.skipImage(ownedId(publicId, sellerUserId), imageId, requireLang(lang));
  }

  private long ownedId(UUID publicId, long sellerUserId) {
    return products.findOwned(publicId, sellerUserId).orElseThrow(CatalogErrors::notFound).id();
  }

  private static String requireLang(String lang) {
    if (!ProductTranslationService.TARGET_LOCALES.contains(lang)) {
      throw CatalogErrors.invalid("lang");
    }
    return lang;
  }

  /** Null-or-blank clears the edit (returned as null); otherwise trimmed and length-checked. */
  private static String editText(String raw, int max, String field) {
    String text = raw.trim();
    if (text.isEmpty()) {
      return null;
    }
    if (text.length() > max) {
      throw CatalogErrors.invalid("invalid " + field);
    }
    return text;
  }
}
