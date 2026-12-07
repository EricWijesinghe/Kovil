package com.kovil.recent.internal;

import com.kovil.recent.api.RecentDtos.RecentCard;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Recently viewed rows. Parameterized JdbcClient only. */
@Repository
class RecentRepository {

  private static final String CARD_COLUMNS =
      "p.public_id, coalesce(p.translations #>> ARRAY[:lang,'title'], p.title) AS title,"
          + " p.price_krw, (SELECT i.url FROM product_images i WHERE i.product_id = p.id"
          + " ORDER BY i.sort, i.id LIMIT 1) AS thumb";

  private final JdbcClient jdbc;

  RecentRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Upserts the view; returns 0 when the product is not live. GREATEST keeps the newest time. */
  int upsertView(long userId, UUID productPublicId, Instant viewedAt) {
    return jdbc.sql(
            """
            INSERT INTO recently_viewed (user_id, product_id, viewed_at)
            SELECT :uid, p.id, :at FROM products p
            WHERE p.public_id = :pid AND p.status = 'LIVE'
            ON CONFLICT (user_id, product_id)
            DO UPDATE SET viewed_at = GREATEST(recently_viewed.viewed_at, EXCLUDED.viewed_at)
            """)
        .param("uid", userId)
        .param("at", Timestamp.from(viewedAt))
        .param("pid", productPublicId)
        .update();
  }

  /** Drops everything beyond the newest {@code keep} rows of one user. */
  void trimTo(long userId, int keep) {
    jdbc.sql(
            """
            DELETE FROM recently_viewed WHERE user_id = :uid AND product_id IN (
              SELECT product_id FROM recently_viewed WHERE user_id = :uid
              ORDER BY viewed_at DESC OFFSET :keep)
            """)
        .param("uid", userId)
        .param("keep", keep)
        .update();
  }

  List<RecentCard> listForUser(long userId, String lang, int limit) {
    return jdbc.sql(
            "SELECT "
                + CARD_COLUMNS
                + " FROM recently_viewed rv JOIN products p ON p.id = rv.product_id"
                + " WHERE rv.user_id = :uid AND p.status = 'LIVE'"
                + " ORDER BY rv.viewed_at DESC LIMIT :limit")
        .param("lang", lang)
        .param("uid", userId)
        .param("limit", limit)
        .query(RecentRepository::card)
        .list();
  }

  /** Live product cards for the given public ids, in no particular order. */
  List<RecentCard> cardsByPublicIds(Collection<UUID> ids, String lang) {
    return jdbc.sql(
            "SELECT "
                + CARD_COLUMNS
                + " FROM products p"
                + " WHERE p.public_id IN (:ids) AND p.status = 'LIVE'")
        .param("lang", lang)
        .param("ids", ids)
        .query(RecentRepository::card)
        .list();
  }

  int deleteAll(long userId) {
    return jdbc.sql("DELETE FROM recently_viewed WHERE user_id = :uid")
        .param("uid", userId)
        .update();
  }

  private static RecentCard card(ResultSet rs, int n) throws SQLException {
    return new RecentCard(
        rs.getObject("public_id", UUID.class),
        rs.getString("title"),
        rs.getLong("price_krw"),
        rs.getString("thumb"));
  }
}
