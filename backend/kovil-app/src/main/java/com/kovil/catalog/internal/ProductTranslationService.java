package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductApproved;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Write path for product translations. Text lands in products.translations (the shape the catalog
 * reads with coalesce), images in product_image_translation. A field the provider does not
 * translate is cleared, so the reader falls back to the Korean original.
 *
 * <p>Generic per field: cosmetics ingredients reuse {@link #translateField} with their own field
 * name.
 */
@Service
public class ProductTranslationService {

  private static final Logger LOG = LoggerFactory.getLogger(ProductTranslationService.class);

  /** Source locale is Korean; English is the only target in the MVP. */
  static final List<String> TARGET_LOCALES = List.of("en");

  private final TranslationApi translations;
  private final JdbcClient jdbc;

  ProductTranslationService(TranslationApi translations, JdbcClient jdbc) {
    this.translations = translations;
    this.jdbc = jdbc;
  }

  /**
   * shortcut: runs in-process after the approval commits, not as a durable job; a failed run leaves
   * the original text and the next approval re-runs it. Move to a queue when a real provider lands.
   */
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void onApproved(ProductApproved event) {
    try {
      findSource(event.productId()).ifPresent(this::translateProduct);
    } catch (DataAccessException e) {
      // A failed translation never fails the approval; the buyer sees the original text.
      LOG.warn("product {} translation skipped: {}", event.productId(), e.getMessage());
    }
  }

  void translateProduct(Source src) {
    for (String lang : TARGET_LOCALES) {
      if (lang.equals(src.sourceLocale())) {
        continue;
      }
      translateField(src.id(), lang, "title", src.title());
      translateField(src.id(), lang, "description", src.description());
      translateImages(src.id(), lang);
    }
  }

  /**
   * Stores the translation of one text field, or clears a stale one. Returns true when a
   * translation was stored. Input the provider rejects (oversize, blank) keeps the original.
   */
  public boolean translateField(long productId, String lang, String field, String source) {
    if (isEdited(productId, lang, field)) {
      return false;
    }
    TranslationResult result = translateOrOriginal(productId, lang, field, source);
    if (result.outcome() == Outcome.TRANSLATED || result.outcome() == Outcome.CACHED) {
      writeField(productId, lang, field, result.text());
      return true;
    }
    clearField(productId, lang, field);
    return false;
  }

  private TranslationResult translateOrOriginal(
      long productId, String lang, String field, String source) {
    if (source == null || source.isBlank()) {
      return new TranslationResult(source, Outcome.UNCHANGED);
    }
    try {
      return translations.translate(source, lang);
    } catch (TranslationInputException e) {
      LOG.warn("product {} field {} not translated: {}", productId, field, e.getMessage());
      return new TranslationResult(source, Outcome.FALLBACK_ORIGINAL);
    }
  }

  void translateImages(long productId, String lang) {
    for (Image image : imagesOf(productId)) {
      if (hasTranslatedImage(image.id(), lang)) {
        continue;
      }
      Optional<String> translated = imageOrEmpty(image.url(), lang);
      upsertImage(image.id(), lang, translated.orElse(null));
    }
  }

  /** Seller edit of the translated title. Re-translation keeps it until the seller edits again. */
  public void editTitle(long productId, String lang, String title) {
    if (!TARGET_LOCALES.contains(lang)) {
      throw CatalogErrors.invalid("lang");
    }
    if (title == null
        || title.isBlank()
        || title.strip().length() > ProductDraftValidator.MAX_TITLE) {
      throw CatalogErrors.invalid("title");
    }
    writeField(productId, lang, "title", title.strip());
    jdbc.sql(
            """
            UPDATE products SET translation_edited = jsonb_set(
              translation_edited, ARRAY[CAST(:lang AS text), 'title'], 'true'::jsonb, true)
            WHERE id = :id
            """)
        .param("id", productId)
        .param("lang", lang)
        .update();
  }

  boolean isEdited(long productId, String lang, String field) {
    return jdbc.sql(
            """
            SELECT coalesce(translation_edited #>> ARRAY[CAST(:lang AS text), CAST(:field AS text)], '')
            FROM products WHERE id = :id
            """)
        .param("id", productId)
        .param("lang", lang)
        .param("field", field)
        .query(String.class)
        .optional()
        .map("true"::equals)
        .orElse(false);
  }

  /** Stored text for one locale, with the seller-edit flag. Null fields when not translated yet. */
  public TextView textView(long productId) {
    return jdbc.sql(
            """
            SELECT title, description,
              translations #>> ARRAY['en','title'] AS title_en,
              translations #>> ARRAY['en','description'] AS description_en,
              coalesce(translation_edited #>> ARRAY['en','title'], '') = 'true' AS title_edited
            FROM products WHERE id = :id
            """)
        .param("id", productId)
        .query(
            (rs, n) ->
                new TextView(
                    rs.getString("title"),
                    rs.getString("description"),
                    rs.getString("title_en"),
                    rs.getString("description_en"),
                    rs.getBoolean("title_edited")))
        .single();
  }

  /** Image translation status for one locale, in product image order. */
  public List<ImageTranslation> imageTranslations(long productId, String lang) {
    return jdbc.sql(
            """
            SELECT i.url, t.translated_url, coalesce(t.status, 'NONE') AS status
            FROM product_images i
            LEFT JOIN product_image_translation t ON t.image_id = i.id AND t.lang = :lang
            WHERE i.product_id = :id ORDER BY i.sort, i.id
            """)
        .param("id", productId)
        .param("lang", lang)
        .query(
            (rs, n) ->
                new ImageTranslation(
                    n, rs.getString("url"), rs.getString("translated_url"), rs.getString("status")))
        .list();
  }

  /** Re-runs the image translation for one position, overwriting the stored result. */
  public ImageTranslation retranslateImage(long productId, int position) {
    Image image = imageAt(productId, position);
    upsertImage(image.id(), "en", imageOrEmpty(image.url(), "en").orElse(null));
    return imageTranslations(productId, "en").get(position);
  }

  /** "번역 안 함": stores no translated image, so buyers see the original. */
  public void skipImage(long productId, int position) {
    upsertImage(imageAt(productId, position).id(), "en", null);
  }

  private Image imageAt(long productId, int position) {
    List<Image> images = imagesOf(productId);
    if (position < 0 || position >= images.size()) {
      throw CatalogErrors.notFound();
    }
    return images.get(position);
  }

  private boolean hasTranslatedImage(long imageId, String lang) {
    return jdbc.sql(
                """
            SELECT count(*) FROM product_image_translation
            WHERE image_id = :id AND lang = :lang AND status = 'TRANSLATED'
            """)
            .param("id", imageId)
            .param("lang", lang)
            .query(Long.class)
            .single()
        > 0;
  }

  private Optional<String> imageOrEmpty(String url, String lang) {
    try {
      return translations.translateImage(url, lang);
    } catch (TranslationInputException e) {
      LOG.warn("image {} not translated: {}", url, e.getMessage());
      return Optional.empty();
    }
  }

  private Optional<Source> findSource(UUID publicId) {
    return jdbc.sql(
            """
            SELECT id, title, description, source_locale FROM products WHERE public_id = :pid
            """)
        .param("pid", publicId)
        .query(
            (rs, n) ->
                new Source(
                    rs.getLong("id"),
                    rs.getString("title"),
                    rs.getString("description"),
                    rs.getString("source_locale")))
        .optional();
  }

  private void writeField(long productId, String lang, String field, String text) {
    jdbc.sql(
            """
            UPDATE products SET translations = jsonb_set(
              jsonb_set(translations, ARRAY[CAST(:lang AS text)],
                coalesce(translations -> CAST(:lang AS text), '{}'::jsonb), true),
              ARRAY[CAST(:lang AS text), CAST(:field AS text)], to_jsonb(CAST(:text AS text)), true)
            WHERE id = :id
            """)
        .param("id", productId)
        .param("lang", lang)
        .param("field", field)
        .param("text", text)
        .update();
  }

  private void clearField(long productId, String lang, String field) {
    jdbc.sql(
            """
            UPDATE products SET translations = translations #- ARRAY[CAST(:lang AS text), CAST(:field AS text)]
            WHERE id = :id
            """)
        .param("id", productId)
        .param("lang", lang)
        .param("field", field)
        .update();
  }

  private List<Image> imagesOf(long productId) {
    return jdbc.sql("SELECT id, url FROM product_images WHERE product_id = :id ORDER BY sort, id")
        .param("id", productId)
        .query((rs, n) -> new Image(rs.getLong("id"), rs.getString("url")))
        .list();
  }

  private void upsertImage(long imageId, String lang, String translatedUrl) {
    jdbc.sql(
            """
            INSERT INTO product_image_translation (image_id, lang, translated_url, status)
            VALUES (:id, :lang, :url, :status)
            ON CONFLICT (image_id, lang) DO UPDATE SET
              translated_url = EXCLUDED.translated_url, status = EXCLUDED.status, updated_at = now()
            """)
        .param("id", imageId)
        .param("lang", lang)
        .param("url", translatedUrl)
        .param("status", translatedUrl == null ? "UNAVAILABLE" : "TRANSLATED")
        .update();
  }

  public record TextView(
      String sourceTitle,
      String sourceDescription,
      String titleEn,
      String descriptionEn,
      boolean titleEdited) {}

  /** position is the 0-based index in product image order. */
  public record ImageTranslation(int position, String url, String translatedUrl, String status) {}

  record Source(long id, String title, String description, String sourceLocale) {}

  record Image(long id, String url) {}
}
