package com.kovil.loyalty.internal;

import com.kovil.loyalty.api.LoyaltyAdminDtos.Adjustment;
import com.kovil.loyalty.api.LoyaltyAdminDtos.Totals;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Staff reads over the points journal and the manual adjustment log. */
@Repository
class PointsAdminRepository {

  private final JdbcClient jdbc;

  PointsAdminRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Totals totals() {
    return jdbc.sql(
            """
            SELECT COALESCE(SUM(points) FILTER (WHERE kind LIKE 'EARN%'), 0) AS issued,
                   COALESCE(SUM(points) FILTER (WHERE kind = 'SPEND_CHECKOUT'), 0) AS used,
                   COALESCE(SUM(points) FILTER (WHERE kind = 'EXPIRE'), 0) AS expired,
                   COALESCE(SUM(points) FILTER (WHERE kind = 'REVERSE_EARN'), 0) AS reclaimed,
                   COALESCE(SUM(points) FILTER (WHERE kind = 'EARN_ADMIN'), 0) AS admin_granted
            FROM points_journal""")
        .query(
            (rs, n) ->
                new Totals(
                    rs.getLong("issued"),
                    rs.getLong("used"),
                    rs.getLong("expired"),
                    rs.getLong("reclaimed"),
                    rs.getLong("admin_granted")))
        .single();
  }

  void insertAdjustment(
      UUID id, long userId, String direction, long points, String reason, long actorId) {
    jdbc.sql(
            """
            INSERT INTO points_admin_adjustment (id, user_id, direction, points, reason, actor_id)
            VALUES (:id, :uid, :dir, :points, :reason, :actor)""")
        .param("id", id)
        .param("uid", userId)
        .param("dir", direction)
        .param("points", points)
        .param("reason", reason)
        .param("actor", actorId)
        .update();
  }

  List<Adjustment> adjustments(long userId, int limit) {
    return jdbc.sql(
            """
            SELECT id, direction, points, reason, created_at FROM points_admin_adjustment
            WHERE user_id = :uid ORDER BY created_at DESC, id DESC LIMIT :limit""")
        .param("uid", userId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new Adjustment(
                    rs.getObject("id", UUID.class),
                    rs.getString("direction"),
                    rs.getLong("points"),
                    rs.getString("reason"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }
}
