package com.kovil.system.ops;

import com.kovil.shared.security.Role;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * Typed view of the ops.* and app.* settings. A missing or malformed stored value falls back to its
 * default, never throws. DEVELOPER is always in allowRoles so maintenance cannot lock out the
 * owner.
 */
public record OpsSettings(
    boolean maintenanceOn,
    String maintenanceMessage,
    Set<Role> allowRoles,
    boolean readOnly,
    Set<String> disabledFeatures,
    Map<String, String> minVersions,
    boolean hardUpdate) {

  /** Maintenance can be bypassed by staff only; customers and sellers never bypass it. */
  static final Set<Role> STAFF_BYPASS_ROLES = EnumSet.of(Role.DEVELOPER, Role.ADMIN, Role.STAFF);

  static final String DEFAULT_FLOOR = "1.0.0";
  private static final int MESSAGE_MAX = 200;

  public static OpsSettings from(Map<String, JsonNode> values) {
    Map<String, String> floors = new HashMap<>();
    for (String platform : OpsKeys.PLATFORMS) {
      floors.put(
          platform, semverOr(values.get(OpsKeys.MIN_VERSION_PREFIX + platform), DEFAULT_FLOOR));
    }
    Set<Role> roles = EnumSet.of(Role.DEVELOPER);
    for (String name : strings(values.get(OpsKeys.MAINTENANCE_ALLOW_ROLES))) {
      roles.addAll(roleOrNone(name));
    }
    String message = text(values.get(OpsKeys.MAINTENANCE_MESSAGE), "");
    return new OpsSettings(
        bool(values.get(OpsKeys.MAINTENANCE_ON), false),
        message.length() > MESSAGE_MAX ? message.substring(0, MESSAGE_MAX) : message,
        roles,
        bool(values.get(OpsKeys.READ_ONLY_MODE), false),
        new LinkedHashSet<>(strings(values.get(OpsKeys.DISABLED_FEATURES))),
        floors,
        "hard".equals(text(values.get(OpsKeys.FORCE_UPDATE_MODE), "soft")));
  }

  private static Set<Role> roleOrNone(String name) {
    for (Role role : STAFF_BYPASS_ROLES) {
      if (role.name().equals(name)) {
        return EnumSet.of(role);
      }
    }
    return EnumSet.noneOf(Role.class);
  }

  private static boolean bool(JsonNode node, boolean fallback) {
    return node != null && node.isBoolean() ? node.asBoolean() : fallback;
  }

  private static String text(JsonNode node, String fallback) {
    return node != null && node.isString() ? node.asString() : fallback;
  }

  private static String semverOr(JsonNode node, String fallback) {
    String v = text(node, null);
    return VersionGate.isSemver(v) ? v : fallback;
  }

  private static Set<String> strings(JsonNode node) {
    Set<String> out = new LinkedHashSet<>();
    if (node != null && node.isArray()) {
      for (JsonNode item : node) {
        if (item.isString()) {
          out.add(item.asString());
        }
      }
    }
    return out;
  }
}
