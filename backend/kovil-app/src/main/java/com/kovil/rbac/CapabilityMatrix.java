package com.kovil.rbac;

import static com.kovil.rbac.DangerDirection.DOWN;
import static com.kovil.rbac.DangerDirection.NONE;
import static com.kovil.rbac.DangerDirection.UP;
import static com.kovil.shared.security.Role.ADMIN;
import static com.kovil.shared.security.Role.DEVELOPER;
import static com.kovil.shared.security.Role.STAFF;

import com.kovil.shared.security.Role;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The single capability table. Every cell the console sees and every write guard derives from these
 * rows. Contract fixture: src/test/resources/capability-matrix.md. s1 key registry will replace the
 * hand-listed keys here.
 */
public final class CapabilityMatrix {

  public static final List<CapabilityRow> ROWS =
      List.of(
          new CapabilityRow("store.name", STAFF, ADMIN, false, NONE),
          new CapabilityRow("store.support_email", STAFF, ADMIN, false, NONE),
          new CapabilityRow("checkout.enabled", ADMIN, DEVELOPER, true, DOWN),
          new CapabilityRow("checkout.payment_request_hours", ADMIN, ADMIN, false, DOWN),
          new CapabilityRow("checkout.min_order_krw", ADMIN, ADMIN, false, UP),
          new CapabilityRow("promo.max_discount_pct", ADMIN, ADMIN, false, UP),
          new CapabilityRow("payments.provider.primary", ADMIN, DEVELOPER, true, NONE),
          new CapabilityRow("security.mfa_required_admin", ADMIN, DEVELOPER, true, DOWN),
          new CapabilityRow("security.session_idle_minutes", ADMIN, DEVELOPER, true, UP),
          new CapabilityRow("security.session_max_hours", ADMIN, DEVELOPER, true, UP),
          new CapabilityRow("security.ip_allowlist_console", ADMIN, DEVELOPER, true, UP),
          new CapabilityRow("security.rate_limit.auth_per_min", ADMIN, DEVELOPER, true, UP),
          new CapabilityRow("security.rate_limit.api_per_min", ADMIN, DEVELOPER, true, UP),
          new CapabilityRow("security.password_min_len", ADMIN, DEVELOPER, true, UP));

  private CapabilityMatrix() {}

  /** Per-key capability cells for a caller holding {@code roles}. Key order is table order. */
  public static Map<String, Capability> forRoles(Set<Role> roles) {
    Map<String, Capability> out = new LinkedHashMap<>();
    for (CapabilityRow row : ROWS) {
      out.put(row.key(), row.capabilityFor(roles));
    }
    return out;
  }

  /** Row for a key, or null when the key is not in the matrix (caller treats as no access). */
  public static CapabilityRow find(String key) {
    return ROWS.stream().filter(r -> r.key().equals(key)).findFirst().orElse(null);
  }
}
