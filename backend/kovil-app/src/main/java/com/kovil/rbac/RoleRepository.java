package com.kovil.rbac;

import com.kovil.shared.security.Role;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class RoleRepository {

  private final JdbcClient jdbc;

  RoleRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Long> userIdFor(UUID publicId) {
    return jdbc.sql("SELECT id FROM users WHERE public_id = :p")
        .param("p", publicId)
        .query(Long.class)
        .optional();
  }

  /** Returns true when a new grant row was written. */
  boolean grant(long userId, Role role, Long grantedBy) {
    int rows =
        jdbc.sql(
                "INSERT INTO user_role (user_id, role, granted_by) VALUES (:u, :r, :g)"
                    + " ON CONFLICT DO NOTHING")
            .param("u", userId)
            .param("r", role.name())
            .param("g", grantedBy)
            .update();
    return rows > 0;
  }

  /** Returns true when a grant row was removed. */
  boolean revoke(long userId, Role role) {
    int rows =
        jdbc.sql("DELETE FROM user_role WHERE user_id = :u AND role = :r")
            .param("u", userId)
            .param("r", role.name())
            .update();
    return rows > 0;
  }
}
