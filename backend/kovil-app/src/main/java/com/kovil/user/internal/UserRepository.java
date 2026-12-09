package com.kovil.user.internal;

import com.kovil.shared.security.Role;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {

  private static final String COLUMNS = "id, public_id, display_name, locale, status";
  private static final RowMapper<UserRow> ROW =
      (rs, n) ->
          new UserRow(
              rs.getLong("id"),
              rs.getObject("public_id", UUID.class),
              rs.getString("display_name"),
              rs.getString("locale"),
              rs.getString("status"));

  private final JdbcClient jdbc;

  public UserRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public Optional<UserRow> findByPublicId(UUID publicId) {
    return jdbc.sql("SELECT " + COLUMNS + " FROM users WHERE public_id = :id")
        .param("id", publicId)
        .query(ROW)
        .optional();
  }

  /** Encrypted contact columns for an admin reveal. Never returned by the regular account reads. */
  public record EncryptedContacts(long id, byte[] emailEnc, byte[] phoneEnc) {}

  public Optional<EncryptedContacts> findEncryptedContacts(UUID publicId) {
    return jdbc.sql("SELECT id, email_enc, phone_enc FROM users WHERE public_id = :id")
        .param("id", publicId)
        .query(
            (rs, n) ->
                new EncryptedContacts(
                    rs.getLong("id"), rs.getBytes("email_enc"), rs.getBytes("phone_enc")))
        .optional();
  }

  /** Same columns keyed by internal id, for step-up re-verification of the caller's own contact. */
  public Optional<EncryptedContacts> findEncryptedContactsById(long id) {
    return jdbc.sql("SELECT id, email_enc, phone_enc FROM users WHERE id = :id")
        .param("id", id)
        .query(
            (rs, n) ->
                new EncryptedContacts(
                    rs.getLong("id"), rs.getBytes("email_enc"), rs.getBytes("phone_enc")))
        .optional();
  }

  private static final String MEMBER_SELECT =
      "SELECT id, public_id, display_name, email_enc, phone_enc, status, created_at FROM users ";
  private static final RowMapper<MemberRow> MEMBER =
      (rs, n) ->
          new MemberRow(
              rs.getLong("id"),
              rs.getObject("public_id", UUID.class),
              rs.getString("display_name"),
              rs.getBytes("email_enc"),
              rs.getBytes("phone_enc"),
              rs.getString("status"),
              rs.getTimestamp("created_at").toInstant());

  public Optional<MemberRow> findMember(UUID publicId) {
    return jdbc.sql(MEMBER_SELECT + "WHERE public_id = :id")
        .param("id", publicId)
        .query(MEMBER)
        .optional();
  }

  /**
   * Name match, newest members first. {@code pattern} is an ILIKE pattern with escaped wildcards.
   */
  public List<MemberRow> searchMembersByName(String pattern, int limit) {
    return jdbc.sql(
            MEMBER_SELECT
                + "WHERE display_name ILIKE :pattern ESCAPE '\\' ORDER BY id DESC LIMIT :limit")
        .param("pattern", pattern)
        .param("limit", limit)
        .query(MEMBER)
        .list();
  }

  public Optional<UserRow> findById(long id) {
    return jdbc.sql("SELECT " + COLUMNS + " FROM users WHERE id = :id")
        .param("id", id)
        .query(ROW)
        .optional();
  }

  public Optional<UserRow> findByEmailBidx(String bidx) {
    return findOneBy("email_bidx", bidx);
  }

  public Optional<UserRow> findByPhoneBidx(String bidx) {
    return findOneBy("phone_bidx", bidx);
  }

  private Optional<UserRow> findOneBy(String column, String bidx) {
    return jdbc.sql("SELECT " + COLUMNS + " FROM users WHERE " + column + " = :bidx")
        .param("bidx", bidx)
        .query(ROW)
        .optional();
  }

  public long insert(
      UUID publicId,
      byte[] emailEnc,
      String emailBidx,
      byte[] phoneEnc,
      String phoneBidx,
      String displayName,
      String locale) {
    return jdbc.sql(
            """
            INSERT INTO users (public_id, email_enc, email_bidx, phone_enc, phone_bidx,
                               display_name, locale)
            VALUES (:publicId, :emailEnc, :emailBidx, :phoneEnc, :phoneBidx, :name, :locale)
            RETURNING id
            """)
        .param("publicId", publicId)
        .param("emailEnc", emailEnc)
        .param("emailBidx", emailBidx)
        .param("phoneEnc", phoneEnc)
        .param("phoneBidx", phoneBidx)
        .param("name", displayName)
        .param("locale", locale)
        .query(Long.class)
        .single();
  }

  /** True when a new row was written; an existing grant is left alone. */
  public boolean grantRoleIfAbsent(long userId, Role role) {
    return jdbc.sql(
                "INSERT INTO user_role (user_id, role) VALUES (:id, :role) ON CONFLICT DO NOTHING")
            .param("id", userId)
            .param("role", role.name())
            .update()
        > 0;
  }

  public List<Long> idsHolding(Role role) {
    return jdbc.sql("SELECT user_id FROM user_role WHERE role = :role ORDER BY user_id")
        .param("role", role.name())
        .query(Long.class)
        .list();
  }

  public boolean anyHolds(Role role) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM user_role WHERE role = :role)")
        .param("role", role.name())
        .query(Boolean.class)
        .single();
  }

  public void grantRole(long userId, Role role) {
    jdbc.sql("INSERT INTO user_role (user_id, role) VALUES (:id, :role)")
        .param("id", userId)
        .param("role", role.name())
        .update();
  }

  public List<Role> roles(long userId) {
    return jdbc
        .sql("SELECT role FROM user_role WHERE user_id = :id ORDER BY role")
        .param("id", userId)
        .query(String.class)
        .list()
        .stream()
        .map(Role::valueOf)
        .toList();
  }

  public void updateName(long userId, String displayName) {
    jdbc.sql("UPDATE users SET display_name = :name, updated_at = now() WHERE id = :id")
        .param("name", displayName)
        .param("id", userId)
        .update();
  }

  public void updateLocale(long userId, String locale) {
    jdbc.sql("UPDATE users SET locale = :locale, updated_at = now() WHERE id = :id")
        .param("locale", locale)
        .param("id", userId)
        .update();
  }

  public void updateStatus(long userId, String status) {
    jdbc.sql("UPDATE users SET status = :status, updated_at = now() WHERE id = :id")
        .param("status", status)
        .param("id", userId)
        .update();
  }
}
