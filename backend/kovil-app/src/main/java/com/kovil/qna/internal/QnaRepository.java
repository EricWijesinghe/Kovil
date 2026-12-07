package com.kovil.qna.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to product questions. Every query is parameterized. */
@Repository
class QnaRepository {

  /** Product lookup for ownership and the ask target (catalog-owned table, read only here). */
  record ProductRef(long id, long sellerId) {}

  private static final String ROW_SELECT = "SELECT " + QnaRow.COLUMNS + QnaRow.FROM;

  private final JdbcClient jdbc;

  QnaRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<ProductRef> findProduct(UUID productPublicId) {
    return jdbc.sql("SELECT id, seller_id FROM products WHERE public_id = :pid")
        .param("pid", productPublicId)
        .query((rs, n) -> new ProductRef(rs.getLong("id"), rs.getLong("seller_id")))
        .optional();
  }

  Optional<QnaRow> findByPublicId(UUID publicId) {
    return jdbc.sql(ROW_SELECT + " WHERE q.public_id = :pid")
        .param("pid", publicId)
        .query(QnaRow::map)
        .optional();
  }

  /** Row lock on the question only (FOR UPDATE OF q); serializes answer and visibility writes. */
  Optional<QnaRow> lockByPublicId(UUID publicId) {
    return jdbc.sql(ROW_SELECT + " WHERE q.public_id = :pid FOR UPDATE OF q")
        .param("pid", publicId)
        .query(QnaRow::map)
        .optional();
  }

  long insert(UUID publicId, long productId, long askerId, boolean secret, String body) {
    return jdbc.sql(
            """
            INSERT INTO product_question (public_id, product_id, asker_id, is_secret, body)
            VALUES (:pid, :product, :asker, :secret, :body)
            RETURNING id\
            """)
        .param("pid", publicId)
        .param("product", productId)
        .param("asker", askerId)
        .param("secret", secret)
        .param("body", body)
        .query(Long.class)
        .single();
  }

  void setAnswer(long id, long sellerId, String answer) {
    jdbc.sql(
            """
            UPDATE product_question
               SET status = 'ANSWERED', answer = :answer, answered_by = :seller,
                   answered_at = now(), updated_at = now()
             WHERE id = :id\
            """)
        .param("id", id)
        .param("seller", sellerId)
        .param("answer", answer)
        .update();
  }

  /** Hidden wins; restoring returns the question to ANSWERED or OPEN depending on its answer. */
  void setVisibility(long id, boolean hidden, String note) {
    jdbc.sql(
            """
            UPDATE product_question
               SET status = CASE WHEN :hidden THEN 'HIDDEN'
                                 WHEN answer IS NULL THEN 'OPEN' ELSE 'ANSWERED' END,
                   moderation_note = :note, updated_at = now()
             WHERE id = :id\
            """)
        .param("id", id)
        .param("hidden", hidden)
        .param("note", note)
        .update();
  }

  List<QnaRow> listPublic(long productId, long afterId, int limit) {
    return jdbc.sql(
            ROW_SELECT
                + """
                 WHERE q.product_id = :product AND q.status <> 'HIDDEN' AND q.id < :after
                 ORDER BY q.id DESC LIMIT :limit\
                """)
        .param("product", productId)
        .param("after", afterId)
        .param("limit", limit)
        .query(QnaRow::map)
        .list();
  }

  List<QnaRow> listByAsker(long userId, long afterId, int limit) {
    return jdbc.sql(
            ROW_SELECT
                + """
                 WHERE q.asker_id = :asker AND q.id < :after
                 ORDER BY q.id DESC LIMIT :limit\
                """)
        .param("asker", userId)
        .param("after", afterId)
        .param("limit", limit)
        .query(QnaRow::map)
        .list();
  }

  List<QnaRow> listForSeller(long sellerId, boolean unansweredOnly, long afterId, int limit) {
    return jdbc.sql(
            ROW_SELECT
                + """
                 WHERE p.seller_id = :seller AND q.status <> 'HIDDEN'
                   AND (NOT :unansweredOnly OR q.status = 'OPEN') AND q.id < :after
                 ORDER BY q.id DESC LIMIT :limit\
                """)
        .param("seller", sellerId)
        .param("unansweredOnly", unansweredOnly)
        .param("after", afterId)
        .param("limit", limit)
        .query(QnaRow::map)
        .list();
  }
}
