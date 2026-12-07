package com.kovil.catalog.internal;

import com.kovil.ai.api.PiiRedactor;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fills products.embedding for LIVE products that lack one, from redacted titles. shortcut: not
 * scheduled yet, invoke from an ops job once search.semantic is enabled.
 */
@Service
class ProductEmbeddingBackfill {

  private final JdbcClient jdbc;
  private final QueryEmbedder embedder;

  ProductEmbeddingBackfill(JdbcClient jdbc, QueryEmbedder embedder) {
    this.jdbc = jdbc;
    this.embedder = embedder;
  }

  /** Returns how many rows received a vector; zero when no embedder is configured. */
  @Transactional
  public int backfill(int batchSize) {
    List<Row> rows =
        jdbc.sql(
                "SELECT id, title FROM products WHERE status = 'LIVE' AND embedding IS NULL"
                    + " ORDER BY id LIMIT :n")
            .param("n", batchSize)
            .query((rs, n) -> new Row(rs.getLong("id"), rs.getString("title")))
            .list();
    int written = 0;
    for (Row row : rows) {
      Optional<float[]> v = embedder.embed(PiiRedactor.redact(row.title()));
      if (v.isPresent() && SemanticRerank.isUsable(v.get())) {
        jdbc.sql("UPDATE products SET embedding = CAST(:vec AS vector) WHERE id = :id")
            .param("vec", SemanticRerank.literal(v.get()))
            .param("id", row.id())
            .update();
        written++;
      }
    }
    return written;
  }

  private record Row(long id, String title) {}
}
