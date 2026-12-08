package com.kovil.system.dashboard;

import com.kovil.shared.security.Role;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Console dashboard widgets. Visibility comes from the caller's roles, the layout from the user.
 */
public enum DashboardWidget {
  ORDERS_TODAY("orders.today", Role.ADMIN),
  PAYOUTS_DUE("payouts.due", Role.ADMIN),
  AI_BUDGET("ai.budget", Role.DEVELOPER),
  FRAUD_QUEUE("fraud.queue", Role.ADMIN),
  FINANCE_REFUNDS("finance.refunds", Role.FINANCE),
  APP_VERSIONS("app.versions", Role.DEVELOPER),
  SYSTEM_HEALTH("system.health", Role.DEVELOPER),
  PRODUCTS_TODAY("products.today", Role.ADMIN),
  TRACKING_ANOMALIES("tracking.anomalies", Role.ADMIN),
  CHATS_OVERDUE("chats.overdue", Role.ADMIN),
  CLAIMS_MEDIATION("claims.mediation", Role.ADMIN);

  private final String id;
  private final Role minRole;

  DashboardWidget(String id, Role minRole) {
    this.id = id;
    this.minRole = minRole;
  }

  public String id() {
    return id;
  }

  /** Capability key the console reads from GET /v1/me/capabilities. */
  public String capabilityKey() {
    return "dashboard.widget." + id;
  }

  /** Roles at or above the widget's minimum role see it. DEVELOPER is the highest role. */
  public boolean visibleTo(Set<Role> roles) {
    return roles.stream().anyMatch(r -> r.ordinal() <= minRole.ordinal());
  }

  public static Optional<DashboardWidget> byId(String id) {
    return Arrays.stream(values()).filter(w -> w.id.equals(id)).findFirst();
  }

  /**
   * Validates a saved order: every id must be a known widget. Duplicates collapse to the first
   * occurrence. Throws IllegalArgumentException on an unknown id.
   */
  public static List<String> validatedOrder(List<String> ids) {
    Set<String> out = new LinkedHashSet<>();
    for (String id : ids) {
      if (byId(id).isEmpty()) {
        throw new IllegalArgumentException("unknown widget: " + id);
      }
      out.add(id);
    }
    return List.copyOf(out);
  }
}
