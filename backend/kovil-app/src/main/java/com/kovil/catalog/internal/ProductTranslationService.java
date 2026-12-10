package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ImageTranslation;
import com.kovil.catalog.api.CatalogDtos.TranslationView;
import com.kovil.catalog.api.ProductApproved;
import com.kovil.translation.api.SupportedLocales;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationProviderException;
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
 * Write path for product translations. Three stores per language: {@code translation_auto} (machine
 * text), {@code translation_edits} (seller text) and {@code translations} (the effective text the
 * catalog reads with coalesce: the seller text when present, else the machine text). Images live in
 * product_image_translation.
 *
 * <p>Generic per field: cosmetics ingredients reuse {@link #translateField} with their own field
 * name ("ingredients").
 */
@Service
public class ProductTranslationService {

  private static final Logger LOG = LoggerFactory.getLogger(ProductTranslationService.class);

  /** Source locale is Korean; every other app locale is a target. */
  static final List<String> TARGET_LOCALES = SupportedLocales.TARGETS;

  /** Column names are fixed constants below, never user input. */
  private static final String EFFECTIVE = "translations";

  private static final String AUTO = "translation_auto";
  private static final String EDITS = "translation_edits";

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

  /**
   * Runs inside the seller's save (s-reg-5: translation on save, not only on approval). shortcut:
   * synchronous provider call on save; a provider outage keeps the current text and is logged, the
   * save still succeeds. Move to a queue when the provider is slow in production.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public void translateSaved(UUID publicId) {
    try {
      findSource(publicId).ifPresent(this::translateProduct);
    } catch (TranslationProviderException e) {
      LOG.warn("product {} translation deferred: {}", publicId, e.getMessage());
    }
  }

  void translateProduct(Source src) {
    for (String lang : TARGET_LOCALES) {
      if (lang.equals(src.sourceLocale())) {
        continue;
      }
      translateField(src.id(), lang, "title", src.title());
      translateField(src.id(), lang, "description", src.description());
      translateField(src.id(), lang, "ingredients", src.ingredients());
      translateImages(src.id(), lang);
    }
  }

  /**
   * Stores the machine translation of one text field and refreshes the effective text (a seller
   * edit still wins). Returns true when a machine translation was stored. Input the provider
   * rejects (oversize, blank) keeps the original.
   */
  public boolean translateField(long productId, String lang, String field, String source) {
    TranslationResult result = translateOrOriginal(productId, lang, field, source);
    String auto =
        result.outcome() == Outcome.TRANSLATED || result.outcome() == Outcome.CACHED
            ? result.text()
            : null;
    putText(AUTO, productId, lang, field, auto);
    refreshEffective(productId, lang, field);
    return auto != null;
  }

  /** Seller text for one field; null clears it and the machine text shows again. */
  public void saveEdit(long productId, String lang, String field, String text) {
    putText(EDITS, productId, lang, field, text);
    refreshEffective(productId, lang, field);
  }

  /**
   * Seller view of one language: source, machine text and seller edit for title and description.
   */
  public TranslationView view(long productId, String lang) {
    return jdbc.sql(
            """
            SELECT title, description,
              translation_auto #>> ARRAY[CAST(:lang AS text), 'title'] AS title_auto,
              translation_edits #>> ARRAY[CAST(:lang AS text), 'title'] AS title_edit,
              translation_auto #>> ARRAY[CAST(:lang AS text), 'description'] AS desc_auto,
              translation_edits #>> ARRAY[CAST(:lang AS text), 'description'] AS desc_edit
            FROM products WHERE id = :id
            """)
        .param("id", productId)
        .param("lang", lang)
        .query(
            (rs, n) ->
                new TranslationView(
                    lang,
                    rs.getString("title"),
                    rs.getString("title_auto"),
                    rs.getString("title_edit"),
                    rs.getString("description"),
                    rs.getString("desc_auto"),
                    rs.getString("desc_edit")))
        .single();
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

  /** Seller text wins over machine text; neither present clears the effective text. */
  private void refreshEffective(long productId, String lang, String field) {
    TextPair pair = texts(productId, lang, field);
    putText(EFFECTIVE, productId, lang, field, pair.edit().orElse(pair.auto().orElse(null)));
  }

  /**
   * Replaces translatedUrl for every image whose saved result was made from the same source. A
   * saved TRANSLATED or SKIPPED result is reused (s-reg-4: no re-translation of an unchanged
   * image).
   */
  void translateImages(long productId, String lang) {
    for (Image image : imagesOf(productId)) {
      if (hasSavedResult(image.id(), lang, image.url())) {
        continue;
      }
      upsertImage(image.id(), lang, image.url(), imageOrEmpty(image.url(), lang).orElse(null));
    }
  }

  /** Seller-triggered re-translation of one image, bypassing the saved result. */
  public ImageTranslation retranslateImage(long productId, long imageId, String lang) {
    Image image = ownedImage(productId, imageId);
    upsertImage(image.id(), lang, image.url(), imageOrEmpty(image.url(), lang).orElse(null));
    return imageView(productId, imageId, lang);
  }

  /** Seller chose not to translate this image; the buyer sees the original. */
  public ImageTranslation skipImage(long productId, long imageId, String lang) {
    Image image = ownedImage(productId, imageId);
    upsertImage(image.id(), lang, image.url(), null, "SKIPPED");
    return imageView(productId, imageId, lang);
  }

  /** Every image of the product with its translation status for one language. */
  public List<ImageTranslation> imageViews(long productId, String lang) {
    return jdbc.sql(
            """
            SELECT i.id, i.url, t.translated_url, t.status
            FROM product_images i
            LEFT JOIN product_image_translation t ON t.image_id = i.id AND t.lang = :lang
            WHERE i.product_id = :id ORDER BY i.sort, i.id
            """)
        .param("id", productId)
        .param("lang", lang)
        .query(
            (rs, n) ->
                new ImageTranslation(
                    rs.getLong("id"),
                    rs.getString("url"),
                    rs.getString("translated_url"),
                    rs.getString("status")))
        .list();
  }

  private ImageTranslation imageView(long productId, long imageId, String lang) {
    return imageViews(productId, lang).stream()
        .filter(v -> v.imageId() == imageId)
        .findFirst()
        .orElseThrow(CatalogErrors::notFound);
  }

  private Image ownedImage(long productId, long imageId) {
    return jdbc.sql("SELECT id, url FROM product_images WHERE id = :img AND product_id = :id")
        .param("img", imageId)
        .param("id", productId)
        .query((rs, n) -> new Image(rs.getLong("id"), rs.getString("url")))
        .optional()
        .orElseThrow(CatalogErrors::notFound);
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
            SELECT id, title, description, source_locale, attrs ->> 'ingredients' AS ingredients
            FROM products WHERE public_id = :pid
            """)
        .param("pid", publicId)
        .query(
            (rs, n) ->
                new Source(
                    rs.getLong("id"),
                    rs.getString("title"),
                    rs.getString("description"),
                    rs.getString("source_locale"),
                    rs.getString("ingredients")))
        .optional();
  }

  private TextPair texts(long productId, String lang, String field) {
    return jdbc.sql(
            """
            SELECT translation_auto #>> ARRAY[CAST(:lang AS text), CAST(:field AS text)] AS auto,
              translation_edits #>> ARRAY[CAST(:lang AS text), CAST(:field AS text)] AS edit
            FROM products WHERE id = :id
            """)
        .param("id", productId)
        .param("lang", lang)
        .param("field", field)
        .query(
            (rs, n) ->
                new TextPair(
                    Optional.ofNullable(rs.getString("auto")),
                    Optional.ofNullable(rs.getString("edit"))))
        .single();
  }

  /** Sets one language field of a products JSON column; null text removes it. */
  private void putText(String column, long productId, String lang, String field, String text) {
    String sql =
        text == null
            ? "UPDATE products SET "
                + column
                + " = "
                + column
                + " #- ARRAY[CAST(:lang AS text), CAST(:field AS text)] WHERE id = :id"
            : "UPDATE products SET "
                + column
                + " = jsonb_set(jsonb_set("
                + column
                + ", ARRAY[CAST(:lang AS text)], coalesce("
                + column
                + " -> CAST(:lang AS text), '{}'::jsonb), true),"
                + " ARRAY[CAST(:lang AS text), CAST(:field AS text)], to_jsonb(CAST(:text AS text)), true)"
                + " WHERE id = :id";
    var statement = jdbc.sql(sql).param("id", productId).param("lang", lang).param("field", field);
    (text == null ? statement : statement.param("text", text)).update();
  }

  private List<Image> imagesOf(long productId) {
    return jdbc.sql("SELECT id, url FROM product_images WHERE product_id = :id ORDER BY sort, id")
        .param("id", productId)
        .query((rs, n) -> new Image(rs.getLong("id"), rs.getString("url")))
        .list();
  }

  private boolean hasSavedResult(long imageId, String lang, String sourceUrl) {
    Long count =
        jdbc.sql(
                """
                SELECT count(*) FROM product_image_translation
                WHERE image_id = :id AND lang = :lang AND source_url = :src
                  AND status IN ('TRANSLATED','SKIPPED')
                """)
            .param("id", imageId)
            .param("lang", lang)
            .param("src", sourceUrl)
            .query(Long.class)
            .single();
    return count > 0;
  }

  private void upsertImage(long imageId, String lang, String sourceUrl, String translatedUrl) {
    upsertImage(
        imageId,
        lang,
        sourceUrl,
        translatedUrl,
        translatedUrl == null ? "UNAVAILABLE" : "TRANSLATED");
  }

  private void upsertImage(
      long imageId, String lang, String sourceUrl, String translatedUrl, String status) {
    jdbc.sql(
            """
            INSERT INTO product_image_translation (image_id, lang, translated_url, status, source_url)
            VALUES (:id, :lang, :url, :status, :src)
            ON CONFLICT (image_id, lang) DO UPDATE SET
              translated_url = EXCLUDED.translated_url, status = EXCLUDED.status,
              source_url = EXCLUDED.source_url, updated_at = now()
            """)
        .param("id", imageId)
        .param("lang", lang)
        .param("url", translatedUrl)
        .param("status", status)
        .param("src", sourceUrl)
        .update();
  }

  /**
   * ingredients is the cosmetics full list from the labelling attributes; null for other products.
   */
  record Source(
      long id, String title, String description, String sourceLocale, String ingredients) {}

  record Image(long id, String url) {}

  record TextPair(Optional<String> auto, Optional<String> edit) {}
}
