package com.kovil.rbac;

import com.kovil.shared.security.Role;
import java.util.List;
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

  /** Row lock on the user: concurrent role changes for one user serialize (no two-role race). */
  Optional<Long> userIdFor(UUID publicId) {
    return jdbc.sql("SELECT id FROM users WHERE public_id = :p FOR UPDATE")
        .param("p", publicId)
        .query(Long.class)
        .optional();
  }

  List<Role> rolesOf(long userId) {
    return jdbc
        .sql("SELECT role FROM user_role WHERE user_id = :u")
        .param("u", userId)
        .query(String.class)
        .list()
        .stream()
        .map(Role::valueOf)
        .toList();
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
