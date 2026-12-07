package com.kovil.referral.internal;

import com.kovil.shared.id.Ids;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL for referral codes, fingerprints, attributions, rewards and welcome packs. */
@Repository
class ReferralRepository {

  private static final String INSERT_CODE =
      "INSERT INTO referral_codes (user_id, code) VALUES (:user, :code) ON CONFLICT DO NOTHING";
  private static final String FIND_CODE = "SELECT code FROM referral_codes WHERE user_id = :user";
  private static final String FIND_REFERRER =
      "SELECT user_id FROM referral_codes WHERE code = :code";
  private static final String ACCOUNT_CREATED = "SELECT created_at FROM users WHERE id = :user";
  private static final String INSERT_FINGERPRINT =
      """
      INSERT INTO account_fingerprints (user_id, device_hash, ip_hash)
      VALUES (:user, :device, :ip) ON CONFLICT DO NOTHING
      """;
  private static final String MATCHES_REFERRER =
      """
      SELECT EXISTS (SELECT 1 FROM account_fingerprints f
                      WHERE f.user_id = :referrer
                        AND (f.device_hash = :device OR f.ip_hash = :ip))
      """;
  private static final String SAME_PHONE =
      """
      SELECT EXISTS (SELECT 1 FROM users a JOIN users b ON b.id = :referee
                      WHERE a.id = :referrer AND a.phone_bidx IS NOT NULL
                        AND a.phone_bidx = b.phone_bidx)
      """;
  private static final String COUNT_BY_REFERRER =
      "SELECT count(*) FROM referrals WHERE referrer_user_id = :referrer AND created_at > :since";
  private static final String COUNT_BY_IP =
      """
      SELECT count(*) FROM referrals r
        JOIN account_fingerprints f ON f.user_id = r.referee_user_id
       WHERE f.ip_hash = :ip AND r.created_at > :since
      """;
  private static final String INSERT_REFERRAL =
      """
      INSERT INTO referrals (public_id, referrer_user_id, referee_user_id, code, status, block_reason)
      VALUES (:publicId, :referrer, :referee, :code, :status, :reason)
      ON CONFLICT (referee_user_id) DO NOTHING
      """;
  private static final String TALLY =
      """
      SELECT count(*) AS n, COALESCE(SUM(referrer_points), 0) AS points
        FROM referrals WHERE referrer_user_id = :referrer AND status = 'REWARDED'
      """;
  private static final String POINTS_SINCE =
      """
      SELECT COALESCE(SUM(referrer_points), 0) FROM referrals
       WHERE referrer_user_id = :referrer AND status = 'REWARDED' AND rewarded_at > :since
      """;
  private static final String FIND_FOR_ORDER =
      """
      SELECT r.id, r.referrer_user_id, r.referee_user_id, o.total_krw
        FROM orders o JOIN referrals r ON r.referee_user_id = o.buyer_id
       WHERE o.id = :order AND r.status = 'ATTRIBUTED'
      """;
  private static final String MARK_REWARDED =
      """
      UPDATE referrals SET status = 'REWARDED', referrer_points = :referrerPoints,
             referee_points = :refereePoints, rewarded_at = :now
       WHERE id = :id AND status = 'ATTRIBUTED'
      """;
  private static final String WELCOME_BLOCKED =
      """
      SELECT EXISTS (SELECT 1 FROM welcome_packs w JOIN account_fingerprints f ON f.user_id = w.user_id
                      WHERE f.device_hash = :device)
          OR (SELECT count(*) FROM welcome_packs w JOIN account_fingerprints f ON f.user_id = w.user_id
               WHERE f.ip_hash = :ip AND w.issued_at > :since) >= :cap
      """;
  private static final String INSERT_WELCOME =
      """
      INSERT INTO welcome_packs (user_id, public_id, bundle_key) VALUES (:user, :publicId, :bundle)
      ON CONFLICT DO NOTHING
      """;

  /** Aggregate of rewarded referrals for one referrer. */
  record Tally(long rewardedCount, long points) {}

  /** A referral whose referee just reached 구매확정 on an order. */
  record AttributedOrder(long referralId, long referrerId, long refereeId, long totalKrw) {}

  private final JdbcClient jdbc;

  ReferralRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<String> findCode(long userId) {
    return jdbc.sql(FIND_CODE).param("user", userId).query(String.class).optional();
  }

  void insertCodeIfAbsent(long userId, String code) {
    jdbc.sql(INSERT_CODE).param("user", userId).param("code", code).update();
  }

  Optional<Long> findReferrerId(String code) {
    return jdbc.sql(FIND_REFERRER).param("code", code).query(Long.class).optional();
  }

  Optional<Instant> accountCreatedAt(long userId) {
    return jdbc.sql(ACCOUNT_CREATED)
        .param("user", userId)
        .query((rs, n) -> rs.getTimestamp("created_at").toInstant())
        .optional();
  }

  void insertFingerprint(long userId, String deviceHash, String ipHash) {
    jdbc.sql(INSERT_FINGERPRINT)
        .param("user", userId)
        .param("device", deviceHash)
        .param("ip", ipHash)
        .update();
  }

  boolean sharesDeviceOrIpWithReferrer(long referrerId, String deviceHash, String ipHash) {
    return jdbc.sql(MATCHES_REFERRER)
        .param("referrer", referrerId)
        .param("device", deviceHash)
        .param("ip", ipHash)
        .query(Boolean.class)
        .single();
  }

  boolean samePhone(long referrerId, long refereeId) {
    return jdbc.sql(SAME_PHONE)
        .param("referrer", referrerId)
        .param("referee", refereeId)
        .query(Boolean.class)
        .single();
  }

  long attributionsByReferrerSince(long referrerId, Instant since) {
    return jdbc.sql(COUNT_BY_REFERRER)
        .param("referrer", referrerId)
        .param("since", Timestamp.from(since))
        .query(Long.class)
        .single();
  }

  long attributionsFromIpSince(String ipHash, Instant since) {
    return jdbc.sql(COUNT_BY_IP)
        .param("ip", ipHash)
        .param("since", Timestamp.from(since))
        .query(Long.class)
        .single();
  }

  /** Returns 1 when inserted, 0 when the referee already has an attribution. */
  int insertReferral(
      long referrerId, long refereeId, String code, String status, String blockReason) {
    return jdbc.sql(INSERT_REFERRAL)
        .param("publicId", Ids.newUuidV7())
        .param("referrer", referrerId)
        .param("referee", refereeId)
        .param("code", code)
        .param("status", status)
        .param("reason", blockReason)
        .update();
  }

  Tally tally(long referrerId) {
    return jdbc.sql(TALLY)
        .param("referrer", referrerId)
        .query((rs, n) -> new Tally(rs.getLong("n"), rs.getLong("points")))
        .single();
  }

  long rewardedPointsSince(long referrerId, Instant since) {
    return jdbc.sql(POINTS_SINCE)
        .param("referrer", referrerId)
        .param("since", Timestamp.from(since))
        .query(Long.class)
        .single();
  }

  Optional<AttributedOrder> findAttributedForOrder(UUID orderId) {
    return jdbc.sql(FIND_FOR_ORDER)
        .param("order", orderId)
        .query(
            (rs, n) ->
                new AttributedOrder(
                    rs.getLong("id"),
                    rs.getLong("referrer_user_id"),
                    rs.getLong("referee_user_id"),
                    rs.getLong("total_krw")))
        .optional();
  }

  /** Serialises reward caps per referrer inside the caller's transaction. */
  void lockReferrer(long referrerId) {
    jdbc.sql("SELECT pg_advisory_xact_lock(:referrer) IS NULL")
        .param("referrer", referrerId)
        .query(Boolean.class)
        .single();
  }

  /** Returns 1 when this call performed the transition, 0 when already rewarded. */
  int markRewarded(long referralId, long referrerPoints, long refereePoints, Instant now) {
    return jdbc.sql(MARK_REWARDED)
        .param("id", referralId)
        .param("referrerPoints", referrerPoints)
        .param("refereePoints", refereePoints)
        .param("now", Timestamp.from(now))
        .update();
  }

  boolean welcomeBlocked(String deviceHash, String ipHash, Instant since, int cap) {
    return jdbc.sql(WELCOME_BLOCKED)
        .param("device", deviceHash)
        .param("ip", ipHash)
        .param("since", Timestamp.from(since))
        .param("cap", cap)
        .query(Boolean.class)
        .single();
  }

  /** Returns true when the pack was newly issued. */
  boolean insertWelcomePack(long userId, String bundleKey) {
    return jdbc.sql(INSERT_WELCOME)
            .param("user", userId)
            .param("publicId", Ids.newUuidV7())
            .param("bundle", bundleKey)
            .update()
        == 1;
  }
}
