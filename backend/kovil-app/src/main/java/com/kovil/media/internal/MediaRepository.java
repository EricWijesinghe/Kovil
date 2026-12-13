package com.kovil.media.internal;

import com.kovil.media.api.MediaPurpose;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to media_asset. Every query is parameterized. Instants bind as Timestamp. */
@Repository
class MediaRepository {

  private static final String COLUMNS =
      "id, owner_id, purpose, content_type, declared_bytes, status, moderation_status, width, height";

  private final JdbcClient jdbc;

  MediaRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  record MediaRow(
      UUID id,
      long ownerId,
      MediaPurpose purpose,
      String contentType,
      int declaredBytes,
      String status,
      String moderationStatus,
      Integer width,
      Integer height) {}

  void insert(
      UUID id,
      long ownerId,
      MediaPurpose purpose,
      String contentType,
      int declaredBytes,
      Instant now) {
    jdbc.sql(
            """
            INSERT INTO media_asset (id, owner_id, purpose, content_type, declared_bytes, created_at, updated_at)
            VALUES (:id, :owner, :purpose, :type, :bytes, :now, :now)
            """)
        .param("id", id)
        .param("owner", ownerId)
        .param("purpose", purpose.name())
        .param("type", contentType)
        .param("bytes", declaredBytes)
        .param("now", Timestamp.from(now))
        .update();
  }

  Optional<MediaRow> findOwned(UUID id, long ownerId) {
    return jdbc.sql("SELECT " + COLUMNS + " FROM media_asset WHERE id = :id AND owner_id = :owner")
        .param("id", id)
        .param("owner", ownerId)
        .query(MediaRepository::toRow)
        .optional();
  }

  List<MediaRow> findByIds(List<UUID> ids) {
    return jdbc.sql("SELECT " + COLUMNS + " FROM media_asset WHERE id IN (:ids)")
        .param("ids", ids)
        .query(MediaRepository::toRow)
        .list();
  }

  /**
   * Flips PENDING_UPLOAD to UPLOADED once the staged object is verified. False if already moved.
   */
  boolean markUploaded(UUID id, Instant now) {
    return transition(
            "UPDATE media_asset SET status = 'UPLOADED', updated_at = :now"
                + " WHERE id = :id AND status = 'PENDING_UPLOAD'",
            id,
            now)
        > 0;
  }

  /** Claims up to {@code limit} uploads for the worker. SKIP LOCKED lets several workers run. */
  List<MediaRow> claimBatch(int limit, Instant now) {
    return jdbc.sql(
            """
            UPDATE media_asset SET status = 'PROCESSING', updated_at = :now
            WHERE id IN (
              SELECT id FROM media_asset WHERE status = 'UPLOADED'
              ORDER BY created_at LIMIT :limit FOR UPDATE SKIP LOCKED)
            RETURNING id, owner_id, purpose, content_type, declared_bytes, status,
                      moderation_status, width, height
            """)
        .param("now", Timestamp.from(now))
        .param("limit", limit)
        .query(MediaRepository::toRow)
        .list();
  }

  /** Width and height are null for originals that are not images (PDF documents). */
  void markReady(UUID id, Integer width, Integer height, Instant now) {
    jdbc.sql(
            """
            UPDATE media_asset SET status = 'READY', moderation_status = 'APPROVED',
                   width = :w, height = :h, updated_at = :now
            WHERE id = :id
            """)
        .param("id", id)
        .param("w", width)
        .param("h", height)
        .param("now", Timestamp.from(now))
        .update();
  }

  void markRejected(UUID id, String reason, Instant now) {
    jdbc.sql(
            """
            UPDATE media_asset SET status = 'REJECTED', moderation_status = 'REJECTED',
                   reject_reason = :reason, updated_at = :now
            WHERE id = :id
            """)
        .param("id", id)
        .param("reason", reason)
        .param("now", Timestamp.from(now))
        .update();
  }

  void markFailed(UUID id, Instant now) {
    transition(
        "UPDATE media_asset SET status = 'FAILED', updated_at = :now WHERE id = :id", id, now);
  }

  private int transition(String sql, UUID id, Instant now) {
    return jdbc.sql(sql).param("id", id).param("now", Timestamp.from(now)).update();
  }

  private static MediaRow toRow(ResultSet rs, int rowNum) throws SQLException {
    return new MediaRow(
        rs.getObject("id", UUID.class),
        rs.getLong("owner_id"),
        MediaPurpose.valueOf(rs.getString("purpose")),
        rs.getString("content_type"),
        rs.getInt("declared_bytes"),
        rs.getString("status"),
        rs.getString("moderation_status"),
        rs.getObject("width", Integer.class),
        rs.getObject("height", Integer.class));
  }
}
