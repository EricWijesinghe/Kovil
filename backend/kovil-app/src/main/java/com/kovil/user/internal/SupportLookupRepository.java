package com.kovil.user.internal;

import com.kovil.user.api.SupportLookupDtos.LookupConsent;
import com.kovil.user.api.SupportLookupDtos.LookupOrder;
import com.kovil.user.api.SupportLookupDtos.LookupSanction;
import com.kovil.user.api.SupportLookupDtos.LookupTicket;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only support queries. Returned rows carry encrypted contacts, which the service masks. */
@Repository
public class SupportLookupRepository {

  /** A search hit before masking. Contacts stay encrypted until the service decrypts them. */
  public record SearchRow(
      UUID publicId,
      String displayName,
      byte[] emailEnc,
      byte[] phoneEnc,
      Instant joinedAt,
      long orderCount) {}

  private final JdbcClient jdbc;

  public SupportLookupRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Name substring (case-insensitive) or exact blind-index match on email or phone. An empty bidx
   * matches nothing. {@code namePattern} must already be escaped for LIKE.
   */
  public List<SearchRow> search(String namePattern, String emailBidx, String phoneBidx, int limit) {
    return jdbc.sql(
            """
            SELECT u.public_id, u.display_name, u.email_enc, u.phone_enc, u.created_at,
                   (SELECT count(*) FROM orders o WHERE o.buyer_id = u.id) AS order_count
              FROM users u
             WHERE u.display_name ILIKE :name ESCAPE '\'
                OR (CAST(:emailBidx AS TEXT) <> '' AND u.email_bidx = :emailBidx)
                OR (CAST(:phoneBidx AS TEXT) <> '' AND u.phone_bidx = :phoneBidx)
             ORDER BY u.id DESC
             LIMIT :limit
            """)
        .param("name", namePattern)
        .param("emailBidx", emailBidx)
        .param("phoneBidx", phoneBidx)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new SearchRow(
                    rs.getObject("public_id", UUID.class),
                    rs.getString("display_name"),
                    rs.getBytes("email_enc"),
                    rs.getBytes("phone_enc"),
                    rs.getTimestamp("created_at").toInstant(),
                    rs.getLong("order_count")))
        .list();
  }

  public List<LookupOrder> orders(long userId, int limit) {
    return jdbc.sql(
            """
            SELECT id, status, total_krw, created_at FROM orders
             WHERE buyer_id = :id ORDER BY created_at DESC LIMIT :limit
            """)
        .param("id", userId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new LookupOrder(
                    rs.getObject("id", UUID.class),
                    rs.getString("status"),
                    rs.getLong("total_krw"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  public List<LookupTicket> tickets(long userId, int limit) {
    return jdbc.sql(
            """
            SELECT id, summary, status, created_at FROM support_ticket
             WHERE user_id = :id ORDER BY created_at DESC LIMIT :limit
            """)
        .param("id", userId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new LookupTicket(
                    rs.getObject("id", UUID.class),
                    rs.getString("summary"),
                    rs.getString("status"),
                    rs.getTimestamp("created_at").toInstant()))
        .list();
  }

  public List<LookupSanction> sanctions(long userId, int limit) {
    return jdbc.sql(
            """
            SELECT s.id, u.public_id AS user_public_id, s.kind, s.status, s.reason,
                   s.starts_at, s.expires_at
              FROM trust_sanction s
              JOIN users u ON u.id = s.subject_user_id
             WHERE s.subject_user_id = :id ORDER BY s.starts_at DESC LIMIT :limit
            """)
        .param("id", userId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new LookupSanction(
                    rs.getObject("id", UUID.class),
                    rs.getObject("user_public_id", UUID.class),
                    rs.getString("kind"),
                    rs.getString("status"),
                    rs.getString("reason"),
                    rs.getTimestamp("starts_at").toInstant(),
                    toInstant(rs, "expires_at"),
                    null))
        .list();
  }

  /** Latest record per consent kind. Granted means not withdrawn. */
  public List<LookupConsent> consents(long userId) {
    return jdbc.sql(
            """
            SELECT DISTINCT ON (kind) kind, granted_at, withdrawn_at FROM consent
             WHERE user_id = :id ORDER BY kind, granted_at DESC
            """)
        .param("id", userId)
        .query(
            (rs, n) -> {
              Instant withdrawn = toInstant(rs, "withdrawn_at");
              Instant granted = rs.getTimestamp("granted_at").toInstant();
              return new LookupConsent(
                  rs.getString("kind"), withdrawn == null, withdrawn == null ? granted : withdrawn);
            })
        .list();
  }

  private static Instant toInstant(ResultSet rs, String column) throws SQLException {
    var ts = rs.getTimestamp(column);
    return ts == null ? null : ts.toInstant();
  }
}
