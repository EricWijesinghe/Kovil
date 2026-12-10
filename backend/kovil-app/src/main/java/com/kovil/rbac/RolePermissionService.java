package com.kovil.rbac;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.kovil.shared.security.Role;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Permission strings granted to roles (ADR-018, table role_permission). Read on every request by
 * the JWT converter, so per-role grants are cached for 30 s. Tokens carry roles only, never
 * permissions.
 */
@Service
public class RolePermissionService {

  private static final Duration TTL = Duration.ofSeconds(30);

  private final JdbcClient jdbc;
  private final LoadingCache<Role, Set<String>> grants;
  private final RoleRepository roleRows;
  private final LoadingCache<Long, Optional<StaffPreset>> presets;

  RolePermissionService(JdbcClient jdbc, RoleRepository roles) {
    this.jdbc = jdbc;
    this.roleRows = roles;
    this.grants = Caffeine.newBuilder().expireAfterWrite(TTL).build(this::load);
    this.presets =
        Caffeine.newBuilder()
            .expireAfterWrite(TTL)
            .build(id -> roles.presetOf(id).flatMap(StaffPreset::parse));
  }

  /** Union of the permissions granted to any of the given roles. */
  public Set<String> permissionsFor(Collection<Role> roles) {
    return roles.stream()
        .flatMap(role -> grants.get(role).stream())
        .collect(Collectors.toUnmodifiableSet());
  }

  /**
   * Permissions for a user. A STAFF account with a preset holds the preset's set instead of the
   * STAFF grants; the account's other roles are unaffected.
   */
  public Set<String> permissionsFor(Collection<Role> held, long userId) {
    if (!held.contains(Role.STAFF)) {
      return permissionsFor(held);
    }
    List<Role> others = held.stream().filter(r -> r != Role.STAFF).toList();
    return StaffPreset.effective(
        presets.get(userId), grants.get(Role.STAFF), permissionsFor(others));
  }

  /** Drops this node's cached preset. Other nodes pick a change up within the 30 s TTL. */
  void evictPreset(long userId) {
    presets.invalidate(userId);
  }

  private Set<String> load(Role role) {
    return jdbc.sql("SELECT permission FROM role_permission WHERE role = :r")
        .param("r", role.name())
        .query(String.class)
        .set();
  }
}
