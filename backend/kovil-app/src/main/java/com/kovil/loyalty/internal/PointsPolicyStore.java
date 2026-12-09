package com.kovil.loyalty.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads and changes the points_policy singleton. Every earn, spend and expiry reads it live. */
@Service
class PointsPolicyStore {

  private final JdbcClient jdbc;

  PointsPolicyStore(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  PointsPolicy current() {
    return jdbc.sql(
            """
            SELECT min_use_points, review_text_points, review_photo_points, review_min_chars,
                   ootd_points, comment_points, comment_daily_max, reclaim_window_days, expiry_months
            FROM points_policy WHERE id = 1""")
        .query(
            (rs, n) ->
                new PointsPolicy(
                    rs.getLong("min_use_points"),
                    rs.getLong("review_text_points"),
                    rs.getLong("review_photo_points"),
                    rs.getInt("review_min_chars"),
                    rs.getLong("ootd_points"),
                    rs.getLong("comment_points"),
                    rs.getInt("comment_daily_max"),
                    rs.getInt("reclaim_window_days"),
                    rs.getInt("expiry_months")))
        .single();
  }

  @Transactional
  void update(PointsPolicy policy, long actorId) {
    jdbc.sql(
            """
            UPDATE points_policy SET min_use_points = :min, review_text_points = :text,
              review_photo_points = :photo, review_min_chars = :chars, ootd_points = :ootd,
              comment_points = :comment, comment_daily_max = :daily,
              reclaim_window_days = :window, expiry_months = :months,
              updated_by = :actor, updated_at = now()
            WHERE id = 1""")
        .param("min", policy.minUsePoints())
        .param("text", policy.reviewTextPoints())
        .param("photo", policy.reviewPhotoPoints())
        .param("chars", policy.reviewMinChars())
        .param("ootd", policy.ootdPoints())
        .param("comment", policy.commentPoints())
        .param("daily", policy.commentDailyMax())
        .param("window", policy.reclaimWindowDays())
        .param("months", policy.expiryMonths())
        .param("actor", actorId)
        .update();
  }
}
