package com.kovil.review.internal;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaView;
import com.kovil.review.api.ReviewDtos.ReviewRequest;
import com.kovil.review.api.ReviewDtos.ReviewStatus;
import com.kovil.review.api.ReviewDtos.ReviewView;
import com.kovil.shared.crypto.BodyMetricCipher;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to review rows and their photos. Every query is parameterized. */
@Repository
class ReviewRepository {

  private final JdbcClient jdbc;
  private final BodyMetricCipher metrics;
  private final RowMapper<ReviewRow> mapper;
  private final MediaApi media;

  ReviewRepository(JdbcClient jdbc, BodyMetricCipher metrics, MediaApi media) {
    this.jdbc = jdbc;
    this.metrics = metrics;
    this.media = media;
    this.mapper = (rs, rowNum) -> ReviewRow.map(rs, rowNum, metrics);
  }

  Optional<ReviewRow> findById(long id) {
    return one("r.id = :id", "id", id, "");
  }

  /** One query for a page of reviews (moderation queue). Keyed by review id. */
  Map<Long, ReviewRow> findAllByIds(List<Long> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }
    return jdbc
        .sql("SELECT " + ReviewRow.COLUMNS + ReviewRow.FROM + " WHERE r.id IN (:ids)")
        .param("ids", ids)
        .query(mapper)
        .list()
        .stream()
        .collect(java.util.stream.Collectors.toMap(ReviewRow::id, r -> r));
  }

  Optional<ReviewRow> findByPublicId(UUID publicId) {
    return one("r.public_id = :pid", "pid", publicId, "");
  }

  Optional<ReviewRow> lockById(long id) {
    return one("r.id = :id", "id", id, " FOR UPDATE OF r");
  }

  /** Row lock on the review only (FOR UPDATE OF r); serializes counters and status changes. */
  Optional<ReviewRow> lockByPublicId(UUID publicId) {
    return one("r.public_id = :pid", "pid", publicId, " FOR UPDATE OF r");
  }

  /** Owner-scoped lock: another user's id yields empty, which callers map to 404. */
  Optional<ReviewRow> lockOwned(UUID publicId, long userId) {
    return jdbc.sql(
            "SELECT "
                + ReviewRow.COLUMNS
                + ReviewRow.FROM
                + " WHERE r.public_id = :pid AND r.user_id = :uid FOR UPDATE OF r")
        .param("pid", publicId)
        .param("uid", userId)
        .query(mapper)
        .optional();
  }

  boolean existsByProductAndUser(UUID productPublicId, long userId) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM review r JOIN products p ON p.id = r.product_id
                            WHERE p.public_id = :pid AND r.user_id = :uid)\
            """)
        .param("pid", productPublicId)
        .param("uid", userId)
        .query(Boolean.class)
        .single();
  }

  Optional<Long> insert(UUID publicId, long productId, long userId, UUID orderId, ReviewRequest r) {
    return jdbc.sql(
            """
            INSERT INTO review (public_id, product_id, user_id, order_id, rating, fit,
                                height_enc, weight_enc, height_band, weight_band,
                                body_opt_in, title, body, usual_size)
            VALUES (:pid, :product, :uid, :order, :rating, :fit, :height, :weight,
                    :heightBand, :weightBand, :optIn, :title, :body, :usualSize)
            ON CONFLICT (product_id, user_id) DO NOTHING
            RETURNING id\
            """)
        .param("pid", publicId)
        .param("product", productId)
        .param("uid", userId)
        .param("order", orderId)
        .param("rating", r.rating())
        .param("fit", r.fit() == null ? null : r.fit().name())
        .param("height", metrics.seal(r.heightCm()))
        .param("weight", metrics.seal(r.weightKg()))
        .param("heightBand", BodyMetricCipher.band(r.heightCm()))
        .param("weightBand", BodyMetricCipher.band(r.weightKg()))
        .param("optIn", r.bodyOptIn())
        .param("title", r.title())
        .param("body", r.body() == null ? "" : r.body())
        .param("usualSize", r.usualSize())
        .query(Long.class)
        .optional();
  }

  void updateContent(long id, ReviewRequest r) {
    jdbc.sql(
            """
            UPDATE review SET rating = :rating, fit = :fit, height_enc = :height,
                   weight_enc = :weight, height_band = :heightBand, weight_band = :weightBand,
                   height_cm = NULL, weight_kg = NULL,
                   body_opt_in = :optIn, title = :title, body = :body,
                   usual_size = :usualSize, updated_at = now()
             WHERE id = :id\
            """)
        .param("id", id)
        .param("rating", r.rating())
        .param("fit", r.fit() == null ? null : r.fit().name())
        .param("height", metrics.seal(r.heightCm()))
        .param("weight", metrics.seal(r.weightKg()))
        .param("heightBand", BodyMetricCipher.band(r.heightCm()))
        .param("weightBand", BodyMetricCipher.band(r.weightKg()))
        .param("optIn", r.bodyOptIn())
        .param("title", r.title())
        .param("body", r.body() == null ? "" : r.body())
        .param("usualSize", r.usualSize())
        .update();
  }

  /**
   * Set when loyalty grants this review's earn; the earn is keyed by (order, product) like the
   * review.
   */
  void markPointsRewarded(long userId, UUID orderId, long productId) {
    jdbc.sql(
            "UPDATE review SET points_rewarded = true WHERE user_id = :uid AND order_id = :order"
                + " AND product_id = :product")
        .param("uid", userId)
        .param("order", orderId)
        .param("product", productId)
        .update();
  }

  /** Any status change ends a report hold; use updateHold to start one. */
  void updateStatus(long id, ReviewStatus status, String moderationNote) {
    updateHold(id, status, moderationNote, null);
  }

  void updateHold(long id, ReviewStatus status, String moderationNote, Instant holdUntil) {
    jdbc.sql(
            "UPDATE review SET status = :status, moderation_note = :note, hold_until = :hold,"
                + " updated_at = now() WHERE id = :id")
        .param("id", id)
        .param("status", status.name())
        .param("note", moderationNote)
        .param("hold", holdUntil == null ? null : Timestamp.from(holdUntil))
        .update();
  }

  /** Held reviews whose hold has run out, oldest first. */
  List<Long> expiredHoldIds(Instant now, int limit) {
    return jdbc.sql(
            "SELECT id FROM review WHERE hold_until IS NOT NULL AND hold_until <= :now"
                + " ORDER BY hold_until LIMIT :limit")
        .param("now", Timestamp.from(now))
        .param("limit", limit)
        .query(Long.class)
        .list();
  }

  void setSellerReply(long id, String body) {
    jdbc.sql(
            "UPDATE review SET seller_reply = :body, seller_reply_at = now(), updated_at = now()"
                + " WHERE id = :id")
        .param("id", id)
        .param("body", body)
        .update();
  }

  void adjustHelpful(long id, int delta) {
    jdbc.sql("UPDATE review SET helpful_count = helpful_count + :delta WHERE id = :id")
        .param("id", id)
        .param("delta", delta)
        .update();
  }

  void delete(long id) {
    jdbc.sql("DELETE FROM review WHERE id = :id").param("id", id).update();
  }

  /** Keyset page of PUBLISHED reviews for one product, newest first. */
  List<ReviewRow> listPublished(long productId, long afterId, int limit) {
    return jdbc.sql(
            "SELECT "
                + ReviewRow.COLUMNS
                + ReviewRow.FROM
                + " WHERE p.id = :product AND r.status = 'PUBLISHED' AND r.id < :after"
                + " ORDER BY r.id DESC LIMIT :limit")
        .param("product", productId)
        .param("after", afterId)
        .param("limit", limit)
        .query(mapper)
        .list();
  }

  /** Keyset page of the caller's own reviews, any status, newest first. */
  List<ReviewRow> listByUser(long userId, long afterId, int limit) {
    return jdbc.sql(
            "SELECT "
                + ReviewRow.COLUMNS
                + ReviewRow.FROM
                + " WHERE r.user_id = :uid AND r.id < :after ORDER BY r.id DESC LIMIT :limit")
        .param("uid", userId)
        .param("after", afterId)
        .param("limit", limit)
        .query(mapper)
        .list();
  }

  void replaceMedia(long reviewId, List<String> keys) {
    jdbc.sql("DELETE FROM review_media WHERE review_id = :id").param("id", reviewId).update();
    for (int i = 0; i < keys.size(); i++) {
      jdbc.sql(
              "INSERT INTO review_media (review_id, position, storage_key)"
                  + " VALUES (:id, :pos, :key)")
          .param("id", reviewId)
          .param("pos", i)
          .param("key", keys.get(i))
          .update();
    }
  }

  List<ReviewView> views(List<ReviewRow> rows) {
    Map<Long, List<String>> stored = mediaFor(rows.stream().map(ReviewRow::id).toList());
    List<UUID> ids =
        stored.values().stream()
            .flatMap(List::stream)
            .map(ReviewMedia::mediaId)
            .flatMap(Optional::stream)
            .toList();
    Map<UUID, MediaView> views =
        ids.isEmpty()
            ? Map.of()
            : media.publicViews(ids).stream()
                .collect(Collectors.toMap(MediaView::id, v -> v, (a, b) -> a));
    return rows.stream()
        .map(
            r -> {
              List<String> mine = stored.getOrDefault(r.id(), List.of());
              return r.toView(
                  mine.stream().filter(ReviewMedia::isLegacyKey).toList(),
                  ReviewMedia.photos(mine, views));
            })
        .toList();
  }

  ReviewView view(ReviewRow row) {
    return views(List.of(row)).get(0);
  }

  private Map<Long, List<String>> mediaFor(List<Long> reviewIds) {
    if (reviewIds.isEmpty()) {
      return Map.of();
    }
    return jdbc
        .sql(
            "SELECT review_id, storage_key FROM review_media"
                + " WHERE review_id IN (:ids) ORDER BY review_id, position")
        .param("ids", reviewIds)
        .query((rs, n) -> new MediaRow(rs.getLong("review_id"), rs.getString("storage_key")))
        .list()
        .stream()
        .collect(
            Collectors.groupingBy(
                MediaRow::reviewId, Collectors.mapping(MediaRow::key, Collectors.toList())));
  }

  private Optional<ReviewRow> one(String where, String param, Object value, String suffix) {
    return jdbc.sql("SELECT " + ReviewRow.COLUMNS + ReviewRow.FROM + " WHERE " + where + suffix)
        .param(param, value)
        .query(mapper)
        .optional();
  }

  private record MediaRow(long reviewId, String key) {}
}
