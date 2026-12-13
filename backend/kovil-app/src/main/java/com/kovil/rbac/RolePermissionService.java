package com.kovil.rbac;

import static com.kovil.shared.security.Permissions.SETTING_CRITICAL_WRITE;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.kovil.shared.security.Role;
import java.time.Duration;
import java.util.Collection;
import java.util.HashSet;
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
 *
 * <p>Implicit grants: DEVELOPER holds every permission in the catalog; ADMIN holds every catalog
 * permission except {@link #ADMIN_BARRED}. Implicit grants are computed here, never seeded.
 */
@Service
public class RolePermissionService {

  private static final Duration TTL = Duration.ofSeconds(30);
  private static final String CATALOG_KEY = "all";

  /** Critical settings stay DEVELOPER-only (ADR-018, ADR-019; see V31 seed comment). */
  static final Set<String> ADMIN_BARRED = Set.of(SETTING_CRITICAL_WRITE);

  private final JdbcClient jdbc;
  private final LoadingCache<Role, Set<String>> grants;
  private final LoadingCache<String, Set<String>> catalog;
  private final LoadingCache<Long, Optional<StaffPreset>> presets;

  RolePermissionService(JdbcClient jdbc, RoleRepository roles) {
    this.jdbc = jdbc;
    this.grants = Caffeine.newBuilder().expireAfterWrite(TTL).build(this::load);
    this.catalog = Caffeine.newBuilder().expireAfterWrite(TTL).build(k -> loadCatalog());
    this.presets =
        Caffeine.newBuilder()
            .expireAfterWrite(TTL)
            .build(id -> roles.presetOf(id).flatMap(StaffPreset::parse));
  }

  /**
   * Explicit grants of the given roles plus implicit grants, as a union. Package-private: callers
   * outside rbac must use {@link #permissionsFor(Collection, long)} so STAFF presets apply.
   */
  Set<String> permissionsFor(Collection<Role> roles) {
    Set<String> explicit =
        roles.stream().flatMap(role -> grants.get(role).stream()).collect(Collectors.toSet());
    return implicitFor(roles, catalog.get(CATALOG_KEY), explicit);
  }

  /** Pure rule: adds the implicit DEVELOPER / ADMIN grants to {@code explicit}. */
  static Set<String> implicitFor(
      Collection<Role> roles, Set<String> catalogCodes, Set<String> explicit) {
    Set<String> out = new HashSet<>(explicit);
    if (roles.contains(Role.DEVELOPER)) {
      out.addAll(catalogCodes);
    } else if (roles.contains(Role.ADMIN)) {
      catalogCodes.stream().filter(code -> !ADMIN_BARRED.contains(code)).forEach(out::add);
    }
    return Set.copyOf(out);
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

  private Set<String> loadCatalog() {
    return jdbc.sql("SELECT code FROM permission").query(String.class).set();
  }
}
