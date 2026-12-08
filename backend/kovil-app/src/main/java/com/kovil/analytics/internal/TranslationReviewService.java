package com.kovil.analytics.internal;

import com.kovil.analytics.api.AnalyticsDtos.ReviewEntry;
import com.kovil.analytics.api.AnalyticsDtos.ReviewUploadResult;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Exports pending English keys for translators and stores their reviewed CSV back. */
@Service
public class TranslationReviewService {

  private static final String LOCALE_PATTERN = "^[a-z]{2}$";

  private final PendingCatalog catalog;
  private final JdbcClient jdbc;

  TranslationReviewService(PendingCatalog catalog, JdbcClient jdbc) {
    this.catalog = catalog;
    this.jdbc = jdbc;
  }

  public String exportCsv(String locale) {
    requireLocale(locale);
    return TranslationCsv.write(catalog.sourceByKey());
  }

  /** Validates the whole file first; nothing is stored unless every row passes. */
  @Transactional
  public ReviewUploadResult upload(String locale, String csv) {
    requireLocale(locale);
    Set<String> known = catalog.sourceByKey().keySet();
    List<ReviewEntry> entries = TranslationCsv.parseUpload(csv, known);
    for (ReviewEntry entry : entries) {
      jdbc.sql(
              """
              INSERT INTO translation_review (locale, key_path, translated_text)
              VALUES (:locale, :key, :text)
              ON CONFLICT (locale, key_path)
              DO UPDATE SET translated_text = EXCLUDED.translated_text, reviewed_at = now()
              """)
          .param("locale", locale)
          .param("key", entry.key())
          .param("text", entry.translation())
          .update();
    }
    int total = TranslationCsv.parse(csv).size() - 1;
    return new ReviewUploadResult(locale, entries.size(), total - entries.size());
  }

  private static void requireLocale(String locale) {
    if (locale == null || !locale.matches(LOCALE_PATTERN)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, TranslationCsv.INVALID, "locale must be xx");
    }
  }
}
