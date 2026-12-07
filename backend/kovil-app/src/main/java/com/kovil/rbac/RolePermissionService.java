package com.kovil.rbac;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.kovil.shared.security.Role;
import java.time.Duration;
import java.util.Collection;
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

  RolePermissionService(JdbcClient jdbc) {
    this.jdbc = jdbc;
    this.grants = Caffeine.newBuilder().expireAfterWrite(TTL).build(this::load);
  }

  /** Union of the permissions granted to any of the given roles. */
  public Set<String> permissionsFor(Collection<Role> roles) {
    return roles.stream()
        .flatMap(role -> grants.get(role).stream())
        .collect(Collectors.toUnmodifiableSet());
  }

  private Set<String> load(Role role) {
    return jdbc.sql("SELECT permission FROM role_permission WHERE role = :r")
        .param("r", role.name())
        .query(String.class)
        .set();
  }
}
