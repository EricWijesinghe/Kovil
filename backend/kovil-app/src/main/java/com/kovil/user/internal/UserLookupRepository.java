package com.kovil.user.internal;

import com.kovil.user.api.UserLookupDtos.LookupConsent;
import com.kovil.user.api.UserLookupDtos.LookupOrder;
import com.kovil.user.api.UserLookupDtos.LookupSanction;
import com.kovil.user.api.UserLookupDtos.LookupTicket;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only queries behind the admin user list, search and support view. Keys stay internal. */
@Repository
public class UserLookupRepository {

  static final int SUPPORT_ROWS = 10;

  /** A staff account row with its encrypted phone for masking. */
  public record StaffRow(
      long id,
      UUID publicId,
      String displayName,
      String status,
      byte[] phoneEnc,
      byte[] emailEnc,
      List<String> roles,
      boolean twoFactorEnabled,
      String lastAction,
      Instant lastActionAt,
      String staffPreset) {}

  /** A name-search hit with its encrypted phone for masking. */
  public record NameRow(
      long id, UUID publicId, String displayName, byte[] phoneEnc, byte[] emailEnc) {}

  /** Join time, completed-order count and nationality code (null if unset) of one member. */
  public record MemberStats(Instant joinedAt, long orderCount, String nationalityCode) {}

  private final JdbcClient jdbc;

  public UserLookupRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Accounts holding a console role, keyset-paged on the internal id; a non-null pattern filters
   * names.
   */
  public List<StaffRow> staffAccounts(long afterId, int limit, String namePattern) {
    String nameFilter = namePattern == null ? "" : " AND u.display_name ILIKE :pattern ESCAPE '\\'";
    var spec =
        jdbc.sql(
            """
            SELECT u.id, u.public_id, u.display_name, u.status, u.phone_enc, u.email_enc,
                   array_agg(r.role ORDER BY r.role) AS roles,
                   EXISTS (SELECT 1 FROM identity i
                           WHERE i.user_id = u.id AND i.provider = 'TOTP') AS totp,
                   la.action AS last_action, la.created_at AS last_action_at,
                   p.preset AS staff_preset
            FROM users u
            JOIN user_role r ON r.user_id = u.id
            LEFT JOIN staff_permission_preset p ON p.user_id = u.id
            -- shortcut: no (actor_id, created_at) index, scans 90 days of audit_log per account; add the index if this list slows
            LEFT JOIN LATERAL (
                SELECT a.action, a.created_at FROM audit_log a
                WHERE a.actor_id = u.id AND a.created_at >= now() - interval '90 days'
                ORDER BY a.created_at DESC LIMIT 1) la ON TRUE
            WHERE r.role IN ('ADMIN', 'DEVELOPER', 'STAFF') AND u.id > :after
            """
                + nameFilter
                + """
            GROUP BY u.id, la.action, la.created_at, p.preset ORDER BY u.id LIMIT :limit
            """);
    if (namePattern != null) {
      spec = spec.param("pattern", namePattern);
    }
    return spec.param("after", afterId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new StaffRow(
                    rs.getLong("id"),
                    rs.getObject("public_id", UUID.class),
                    rs.getString("display_name"),
                    rs.getString("status"),
                    rs.getBytes("phone_enc"),
                    rs.getBytes("email_enc"),
                    Arrays.asList((String[]) rs.getArray("roles").getArray()),
                    rs.getBoolean("totp"),
                    rs.getString("last_action"),
                    instant(rs.getTimestamp("last_action_at")),
                    rs.getString("staff_preset")))
        .list();
  }

  /** Case-insensitive name match; the pattern is already escaped. Deleted accounts are excluded. */
  public List<NameRow> searchNames(String pattern, long afterId, int limit) {
    return jdbc.sql(
            """
            SELECT id, public_id, display_name, phone_enc, email_enc FROM users
            WHERE display_name ILIKE :pattern ESCAPE '\\' AND status <> 'DELETED' AND id > :after
            ORDER BY id LIMIT :limit
            """)
        .param("pattern", pattern)
        .param("after", afterId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new NameRow(
                    rs.getLong("id"),
                    rs.getObject("public_id", UUID.class),
                    rs.getString("display_name"),
                    rs.getBytes("phone_enc"),
                    rs.getBytes("email_enc")))
        .list();
  }

  public MemberStats memberStats(long userId) {
    return jdbc.sql(
            """
            SELECT created_at, nationality_code,
                   (SELECT count(*) FROM orders o WHERE o.buyer_id = users.id) AS orders
            FROM users WHERE id = :id
            """)
        .param("id", userId)
        .query(
            (rs, n) ->
                new MemberStats(
                    instant(rs.getTimestamp("created_at")),
                    rs.getLong("orders"),
                    rs.getString("nationality_code")))
        .single();
  }

  public List<LookupOrder> recentOrders(long userId) {
    return jdbc.sql(
            "SELECT id, status, total_krw, created_at FROM orders WHERE buyer_id = :u"
                + " ORDER BY created_at DESC LIMIT :limit")
        .param("u", userId)
        .param("limit", SUPPORT_ROWS)
        .query(
            (rs, n) ->
                new LookupOrder(
                    rs.getObject("id", UUID.class),
                    rs.getString("status"),
                    rs.getLong("total_krw"),
                    instant(rs.getTimestamp("created_at"))))
        .list();
  }

  public List<LookupTicket> recentTickets(long userId) {
    return jdbc.sql(
            "SELECT id, summary, status, created_at FROM support_ticket WHERE user_id = :u"
                + " ORDER BY created_at DESC LIMIT :limit")
        .param("u", userId)
        .param("limit", SUPPORT_ROWS)
        .query(
            (rs, n) ->
                new LookupTicket(
                    rs.getObject("id", UUID.class),
                    rs.getString("summary"),
                    rs.getString("status"),
                    instant(rs.getTimestamp("created_at"))))
        .list();
  }

  public List<LookupSanction> recentSanctions(long userId) {
    return jdbc.sql(
            "SELECT id, kind, status, reason, starts_at, expires_at FROM trust_sanction"
                + " WHERE subject_user_id = :u ORDER BY created_at DESC LIMIT :limit")
        .param("u", userId)
        .param("limit", SUPPORT_ROWS)
        .query(
            (rs, n) ->
                new LookupSanction(
                    rs.getObject("id", UUID.class),
                    rs.getString("kind"),
                    rs.getString("status"),
                    rs.getString("reason"),
                    instant(rs.getTimestamp("starts_at")),
                    instant(rs.getTimestamp("expires_at"))))
        .list();
  }

  /** Latest record per consent kind; granted while not withdrawn. */
  public List<LookupConsent> latestConsents(long userId) {
    return jdbc.sql(
            "SELECT DISTINCT ON (kind) kind, granted_at, withdrawn_at FROM consent"
                + " WHERE user_id = :u ORDER BY kind, granted_at DESC")
        .param("u", userId)
        .query(
            (rs, n) ->
                new LookupConsent(
                    rs.getString("kind"),
                    rs.getTimestamp("withdrawn_at") == null,
                    instant(rs.getTimestamp("granted_at"))))
        .list();
  }

  private static Instant instant(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }
}
