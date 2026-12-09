package com.kovil.loyalty.internal;

import com.kovil.loyalty.api.AdminPointsDtos.MemberEntry;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Staff points queries and the policy write. Parameterized JdbcClient only. */
@Repository
class PointsAdminRepository {

  record KindTotal(String kind, long points) {}

  record Account(long balance, long owed) {}

  private final JdbcClient jdbc;

  PointsAdminRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  boolean userExists(long userId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM users WHERE id = :uid)")
        .param("uid", userId)
        .query(Boolean.class)
        .single();
  }

  void updatePolicy(PointPolicy policy, long actorId) {
    jdbc.sql(
            """
            UPDATE points_policy SET review_text_points = :text, review_photo_points = :photo,
                ootd_points = :ootd, comment_points = :comment, comment_daily_max = :max,
                validity_months = :months, updated_by = :actor, updated_at = now()
            WHERE id = 1""")
        .param("text", policy.reviewTextPoints())
        .param("photo", policy.reviewPhotoPoints())
        .param("ootd", policy.ootdPoints())
        .param("comment", policy.commentPoints())
        .param("max", policy.commentDailyMax())
        .param("months", policy.validityMonths())
        .param("actor", actorId)
        .update();
  }

  /** Points booked per journal kind since {@code since}. */
  List<KindTotal> totalsSince(Instant since) {
    return jdbc.sql(
            "SELECT kind, COALESCE(SUM(points), 0) AS total FROM points_journal"
                + " WHERE created_at >= :since GROUP BY kind")
        .param("since", Timestamp.from(since))
        .query((rs, n) -> new KindTotal(rs.getString("kind"), rs.getLong("total")))
        .list();
  }

  Account account(long userId) {
    return jdbc.sql("SELECT balance, owed FROM points_account WHERE user_id = :uid")
        .param("uid", userId)
        .query((rs, n) -> new Account(rs.getLong("balance"), rs.getLong("owed")))
        .optional()
        .orElse(new Account(0L, 0L));
  }

  /** Newest first. Admin actions show their reason; other rows show null. */
  List<MemberEntry> entries(long userId, int limit) {
    return jdbc.sql(
            """
            SELECT j.id, j.kind, e.points, j.created_at, a.reason
            FROM points_entry e JOIN points_journal j ON j.id = e.journal_id
            LEFT JOIN points_admin_action a
                ON a.user_id = j.user_id AND j.source_key = 'admin:' || a.id::text
            WHERE j.user_id = :uid AND e.account = 'MEMBER'
            ORDER BY j.created_at DESC, j.id DESC LIMIT :limit""")
        .param("uid", userId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new MemberEntry(
                    rs.getObject("id", UUID.class),
                    rs.getString("kind"),
                    rs.getLong("points"),
                    rs.getTimestamp("created_at").toInstant(),
                    rs.getString("reason")))
        .list();
  }

  /** False when this request id was already recorded, so the caller posts nothing. */
  boolean insertAction(
      UUID id, long userId, String action, long points, String reason, long actorId) {
    return jdbc.sql(
                """
                INSERT INTO points_admin_action (id, user_id, action, points, reason, actor_id)
                VALUES (:id, :uid, :action, :points, :reason, :actor)
                ON CONFLICT (id) DO NOTHING""")
            .param("id", id)
            .param("uid", userId)
            .param("action", action)
            .param("points", points)
            .param("reason", reason)
            .param("actor", actorId)
            .update()
        == 1;
  }
}
