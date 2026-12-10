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

  Optional<String> presetOf(long userId) {
    return jdbc.sql("SELECT preset FROM staff_permission_preset WHERE user_id = :u")
        .param("u", userId)
        .query(String.class)
        .optional();
  }

  /** Sets the account's preset, or clears it when {@code preset} is empty. */
  void setPreset(long userId, Optional<StaffPreset> preset, Long grantedBy) {
    if (preset.isEmpty()) {
      jdbc.sql("DELETE FROM staff_permission_preset WHERE user_id = :u")
          .param("u", userId)
          .update();
      return;
    }
    jdbc.sql(
            "INSERT INTO staff_permission_preset (user_id, preset, granted_by) VALUES (:u, :p, :g)"
                + " ON CONFLICT (user_id) DO UPDATE SET preset = EXCLUDED.preset,"
                + " granted_by = EXCLUDED.granted_by, updated_at = now()")
        .param("u", userId)
        .param("p", preset.get().name())
        .param("g", grantedBy)
        .update();
  }
}
