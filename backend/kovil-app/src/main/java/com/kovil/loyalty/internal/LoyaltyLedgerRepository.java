package com.kovil.loyalty.internal;

import com.kovil.shared.id.Ids;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Ledger writes and row locks. Callers hold the account lock before touching lots. */
@Repository
class LoyaltyLedgerRepository {

  record Lot(UUID id, long userId, long remaining) {}

  private final JdbcClient jdbc;

  LoyaltyLedgerRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** True when the journal is new for (user, kind, sourceKey); false on a replay. */
  boolean insertJournal(UUID id, long userId, String kind, String sourceKey, long points) {
    return jdbc.sql(
                """
                INSERT INTO points_journal (id, user_id, kind, source_key, points)
                VALUES (:id, :uid, :kind, :key, :points)
                ON CONFLICT (user_id, kind, source_key) DO NOTHING""")
            .param("id", id)
            .param("uid", userId)
            .param("kind", kind)
            .param("key", sourceKey)
            .param("points", points)
            .update()
        == 1;
  }

  /** Writes both legs; the deferred trigger checks they net to zero at commit. */
  void insertEntries(UUID journalId, long memberPoints) {
    jdbc.sql(
            """
            INSERT INTO points_entry (id, journal_id, account, points) VALUES
              (:m, :j, 'MEMBER', :member), (:l, :j, 'LIABILITY', :liability)""")
        .param("m", Ids.newUuidV7())
        .param("l", Ids.newUuidV7())
        .param("j", journalId)
        .param("member", memberPoints)
        .param("liability", -memberPoints)
        .update();
  }

  void insertLot(UUID id, long userId, UUID journalId, long points, Instant expiresAt) {
    jdbc.sql(
            """
            INSERT INTO points_lot (id, user_id, journal_id, remaining, expires_at)
            VALUES (:id, :uid, :j, :points, :exp)""")
        .param("id", id)
        .param("uid", userId)
        .param("j", journalId)
        .param("points", points)
        .param("exp", Timestamp.from(expiresAt))
        .update();
  }

  /** Creates the account on first earn. Upsert only for credits: CHECKs run on the proposed row. */
  void addCredit(long userId, long points) {
    jdbc.sql(
            """
            INSERT INTO points_account (user_id, balance) VALUES (:uid, :delta)
            ON CONFLICT (user_id) DO UPDATE
              SET balance = points_account.balance + EXCLUDED.balance, updated_at = now()""")
        .param("uid", userId)
        .param("delta", points)
        .update();
  }

  /** Debits an existing account; the CHECK (balance >= 0) refuses an overdraw. */
  void addDebit(long userId, long points) {
    jdbc.sql(
            """
            UPDATE points_account SET balance = balance - :points, updated_at = now()
            WHERE user_id = :uid""")
        .param("uid", userId)
        .param("points", points)
        .update();
  }

  long lockBalance(long userId) {
    return jdbc.sql("SELECT balance FROM points_account WHERE user_id = :uid FOR UPDATE")
        .param("uid", userId)
        .query(Long.class)
        .optional()
        .orElse(0L);
  }

  /** Open lots in FIFO order (earliest expiry first), locked for the spend. */
  List<Lot> lockOpenLots(long userId, Instant now) {
    return jdbc.sql(
            """
            SELECT id, user_id, remaining FROM points_lot
            WHERE user_id = :uid AND remaining > 0 AND expires_at > :now
            ORDER BY expires_at, id FOR UPDATE""")
        .param("uid", userId)
        .param("now", Timestamp.from(now))
        .query(
            (rs, n) ->
                new Lot(
                    rs.getObject("id", UUID.class), rs.getLong("user_id"), rs.getLong("remaining")))
        .list();
  }

  /** Lots past expiry that still hold points, locked so a concurrent spend waits. */
  List<Lot> lockExpiredLots(long userId, Instant now) {
    return jdbc.sql(
            """
            SELECT id, user_id, remaining FROM points_lot
            WHERE user_id = :uid AND remaining > 0 AND expires_at <= :now
            ORDER BY expires_at, id FOR UPDATE""")
        .param("uid", userId)
        .param("now", Timestamp.from(now))
        .query(
            (rs, n) ->
                new Lot(
                    rs.getObject("id", UUID.class), rs.getLong("user_id"), rs.getLong("remaining")))
        .list();
  }

  void setRemaining(UUID lotId, long remaining) {
    jdbc.sql("UPDATE points_lot SET remaining = :r WHERE id = :id")
        .param("r", remaining)
        .param("id", lotId)
        .update();
  }

  List<Long> usersWithExpiredLots(Instant now, int limit) {
    return jdbc.sql(
            """
            SELECT DISTINCT user_id FROM points_lot
            WHERE remaining > 0 AND expires_at <= :now LIMIT :limit""")
        .param("now", Timestamp.from(now))
        .param("limit", limit)
        .query(Long.class)
        .list();
  }

  /** Points still owed to the ledger after a clawback the balance could not cover. */
  long lockOwed(long userId) {
    return jdbc.sql("SELECT owed FROM points_account WHERE user_id = :uid FOR UPDATE")
        .param("uid", userId)
        .query(Long.class)
        .optional()
        .orElse(0L);
  }

  void addOwed(long userId, long delta) {
    jdbc.sql(
            """
            INSERT INTO points_account (user_id, owed) VALUES (:uid, :d)
            ON CONFLICT (user_id) DO UPDATE SET owed = points_account.owed + EXCLUDED.owed, updated_at = now()""")
        .param("uid", userId)
        .param("d", delta)
        .update();
  }

  /** Per-user transaction lock that serialises the activity daily cap check. */
  void lockActivity(long userId) {
    jdbc.sql("SELECT COUNT(*) FROM (SELECT n_xact_lock(hashtext('activity_points:' || :uid))) x")
        .param("uid", userId)
        .query(Long.class)
        .single();
  }

  /** Points of one journal row, 0 when none. */
  long journalPoints(long userId, String kind, String sourceKey) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(points), 0) FROM points_journal"
                + " WHERE user_id = :uid AND kind = :k AND source_key = :s")
        .param("uid", userId)
        .param("k", kind)
        .param("s", sourceKey)
        .query(Long.class)
        .single();
  }

  /**
   * Points already reversed or restored under one order's key prefix, across cancels and returns.
   */
  long journalPointsWithPrefix(long userId, String kind, String keyPrefix) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(points), 0) FROM points_journal"
                + " WHERE user_id = :uid AND kind = :k AND starts_with(source_key, :p)")
        .param("uid", userId)
        .param("k", kind)
        .param("p", keyPrefix)
        .query(Long.class)
        .single();
  }

  /** The admin-edited policy row; the migration seeds it, so it always exists. */
  PointPolicy policy() {
    return jdbc.sql(
            """
            SELECT review_text_points, review_photo_points, ootd_points, comment_points,
                   comment_daily_max, validity_months
            FROM points_policy WHERE id = 1""")
        .query(
            (rs, n) ->
                new PointPolicy(
                    rs.getLong("review_text_points"),
                    rs.getLong("review_photo_points"),
                    rs.getLong("ootd_points"),
                    rs.getLong("comment_points"),
                    rs.getInt("comment_daily_max"),
                    rs.getInt("validity_months")))
        .single();
  }

  Optional<UUID> orderIdOfSellerOrder(UUID sellerOrderId) {
    return jdbc.sql("SELECT order_id FROM seller_orders WHERE id = :id")
        .param("id", sellerOrderId)
        .query(UUID.class)
        .optional();
  }
}
