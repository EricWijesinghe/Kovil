package com.kovil.catalog.internal;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Category suggestion rows, one per product. Parameterized JdbcClient only. */
@Repository
class ProductCategorySuggestionRepository {

  /**
   * Suggested category as shown to staff; name follows the product source locale with en/ko/slug
   * fallback.
   */
  record SuggestionRow(UUID categoryId, String categoryName, double confidence, String source) {}

  private final JdbcClient jdbc;

  ProductCategorySuggestionRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** A fresh submit clears any previous staff decision. */
  void upsert(long productId, long categoryId, double confidence, String source) {
    jdbc.sql(
            """
            INSERT INTO product_category_suggestion (product_id, suggested_category_id, confidence, source)
            VALUES (:pid, :cat, :conf, :source)
            ON CONFLICT (product_id) DO UPDATE SET suggested_category_id = EXCLUDED.suggested_category_id,
              confidence = EXCLUDED.confidence, source = EXCLUDED.source,
              overridden_category_id = NULL, decided_by = NULL, decided_at = NULL, created_at = now()
            """)
        .param("pid", productId)
        .param("cat", categoryId)
        .param("conf", confidence)
        .param("source", source)
        .update();
  }

  void recordOverride(long productId, long categoryId, long reviewerId) {
    jdbc.sql(
            """
            UPDATE product_category_suggestion SET overridden_category_id = :cat,
              decided_by = :reviewer, decided_at = now()
            WHERE product_id = :pid
            """)
        .param("pid", productId)
        .param("cat", categoryId)
        .param("reviewer", reviewerId)
        .update();
  }

  Optional<SuggestionRow> find(long productId, String lang) {
    return jdbc.sql(
            """
            SELECT c.public_id, coalesce(c.names ->> :lang, c.names ->> 'en', c.names ->> 'ko', c.slug) AS name,
              s.confidence, s.source
            FROM product_category_suggestion s JOIN categories c ON c.id = s.suggested_category_id
            WHERE s.product_id = :pid
            """)
        .param("pid", productId)
        .param("lang", lang)
        .query(
            (rs, n) ->
                new SuggestionRow(
                    rs.getObject("public_id", UUID.class),
                    rs.getString("name"),
                    rs.getDouble("confidence"),
                    rs.getString("source")))
        .optional();
  }
}
