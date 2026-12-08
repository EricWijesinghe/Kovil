package com.kovil.loyalty.internal;

import com.kovil.loyalty.api.LoyaltyDtos;
import com.kovil.loyalty.api.LoyaltyDtos.HistoryItem;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads for balance, history, tiers and the order facts captured from payments. */
@Repository
class LoyaltyQueryRepository {

  record Account(long balance, String tier) {}

  record OrderFact(long buyerId, long amountKrw) {}

  record Spend(long buyerId, long amountKrw) {}

  private final JdbcClient jdbc;

  LoyaltyQueryRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Account> account(long userId) {
    return jdbc.sql("SELECT balance, tier FROM points_account WHERE user_id = :uid")
        .param("uid", userId)
        .query((rs, n) -> new Account(rs.getLong("balance"), rs.getString("tier")))
        .optional();
  }

  record EarnedJournal(long points, Instant createdAt) {}

  Optional<EarnedJournal> earnedJournal(long userId, String kind, String sourceKey) {
    return jdbc.sql(
            "SELECT points, created_at FROM points_journal"
                + " WHERE user_id = :uid AND kind = :k AND source_key = :s")
        .param("uid", userId)
        .param("k", kind)
        .param("s", sourceKey)
        .query(
            (rs, n) ->
                new EarnedJournal(rs.getLong("points"), rs.getTimestamp("created_at").toInstant()))
        .optional();
  }

  long journalCountSince(long userId, String kind, Instant since) {
    return jdbc.sql(
            "SELECT COUNT(*) FROM points_journal"
                + " WHERE user_id = :uid AND kind = :k AND created_at >= :since")
        .param("uid", userId)
        .param("k", kind)
        .param("since", Timestamp.from(since))
        .query(Long.class)
        .single();
  }

  boolean hasJournal(long userId, String kind, String sourceKey) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM points_journal"
                + " WHERE user_id = :uid AND kind = :kind AND source_key = :key)")
        .param("uid", userId)
        .param("kind", kind)
        .param("key", sourceKey)
        .query(Boolean.class)
        .single();
  }

  List<HistoryItem> history(long userId, int limit) {
    return jdbc.sql(
            """
            SELECT j.id, j.kind, e.points, j.created_at
            FROM points_entry e JOIN points_journal j ON j.id = e.journal_id
            WHERE j.user_id = :uid AND e.account = 'MEMBER'
            ORDER BY j.created_at DESC, j.id DESC LIMIT :limit""")
        .param("uid", userId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new HistoryItem(
                    rs.getObject("id", UUID.class),
                    rs.getString("kind"),
                    rs.getLong("points"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  /** Records the paid order amount. A replayed payment event is a no-op. */
  void insertOrderFact(UUID orderId, long buyerId, long amountKrw, Instant paidAt) {
    jdbc.sql(
            """
            INSERT INTO loyalty_order_fact (order_id, buyer_id, amount_krw, paid_at)
            VALUES (:oid, :buyer, :amount, :paid) ON CONFLICT (order_id) DO NOTHING""")
        .param("oid", orderId)
        .param("buyer", buyerId)
        .param("amount", amountKrw)
        .param("paid", Timestamp.from(paidAt))
        .update();
  }

  Optional<OrderFact> orderFact(UUID orderId) {
    return jdbc.sql("SELECT buyer_id, amount_krw FROM loyalty_order_fact WHERE order_id = :oid")
        .param("oid", orderId)
        .query((rs, n) -> new OrderFact(rs.getLong("buyer_id"), rs.getLong("amount_krw")))
        .optional();
  }

  /**
   * The part of a paid order still owed to the buyer: paid total scaled by the unreturned,
   * uncancelled share of the settlement lines. Equals paid when nothing has been reversed.
   */
  long eligibleAmount(UUID orderId, long paidKrw) {
    var totals =
        jdbc.sql(
                """
                SELECT COALESCE(SUM(gross_krw), 0) AS gross,
                       COALESCE(SUM(gross_krw - refunded_payable_krw - refunded_fee_krw), 0) AS remaining
                  FROM seller_settlement WHERE order_id = :oid""")
            .param("oid", orderId)
            .query((rs, n) -> new long[] {rs.getLong("gross"), rs.getLong("remaining")})
            .single();
    long gross = totals[0];
    if (gross == 0) {
      return paidKrw;
    }
    return Math.multiplyExact(paidKrw, totals[1]) / gross;
  }

  List<Spend> paidSpendSince(Instant since) {
    return jdbc.sql(
            """
            SELECT buyer_id, SUM(amount_krw) AS total FROM loyalty_order_fact
            WHERE paid_at >= :since GROUP BY buyer_id""")
        .param("since", Timestamp.from(since))
        .query((rs, n) -> new Spend(rs.getLong("buyer_id"), rs.getLong("total")))
        .list();
  }

  /** Accounts that dropped out of the window fall back to BRONZE. */
  void resetTiersWithoutSpendSince(Instant since) {
    jdbc.sql(
            """
            UPDATE points_account SET tier = 'BRONZE', updated_at = now()
            WHERE tier <> 'BRONZE' AND user_id NOT IN
              (SELECT buyer_id FROM loyalty_order_fact WHERE paid_at >= :since)""")
        .param("since", Timestamp.from(since))
        .update();
  }

  boolean userExists(long userId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM users WHERE id = :uid)")
        .param("uid", userId)
        .query(Boolean.class)
        .single();
  }

  /**
   * Lifetime totals over the whole journal. shortcut: full scan, upgrade to a daily rollup when
   * journal grows.
   */
  LoyaltyDtos.PointsSummary summary() {
    return jdbc.sql(
            """
            SELECT COALESCE(SUM(points) FILTER (WHERE kind LIKE 'EARN%' OR kind = 'ADMIN_GRANT'), 0) AS issued,
                   COALESCE(SUM(points) FILTER (WHERE kind = 'SPEND_CHECKOUT'), 0) AS used,
                   COALESCE(SUM(points) FILTER (WHERE kind = 'EXPIRE'), 0) AS expired,
                   COALESCE(SUM(points) FILTER (WHERE kind = 'REVERSE_EARN'), 0) AS reclaimed
            FROM points_journal""")
        .query(
            (rs, n) ->
                new LoyaltyDtos.PointsSummary(
                    rs.getLong("issued"),
                    rs.getLong("used"),
                    rs.getLong("expired"),
                    rs.getLong("reclaimed")))
        .single();
  }

  void setTier(long userId, String tier) {
    jdbc.sql(
            """
            INSERT INTO points_account (user_id, tier) VALUES (:uid, :tier)
            ON CONFLICT (user_id) DO UPDATE SET tier = EXCLUDED.tier, updated_at = now()""")
        .param("uid", userId)
        .param("tier", tier)
        .update();
  }
}
