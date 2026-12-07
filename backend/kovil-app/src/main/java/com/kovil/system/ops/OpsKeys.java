package com.kovil.system.ops;

import java.util.List;
import java.util.Set;

/**
 * Keys owned by the ops console: maintenance, version floors and kill switches (spec 2.16-2.17).
 */
public final class OpsKeys {

  public static final String MAINTENANCE_ON = "ops.maintenance_on";
  public static final String MAINTENANCE_MESSAGE = "ops.maintenance_message";
  public static final String MAINTENANCE_ALLOW_ROLES = "ops.maintenance_allow_roles";
  public static final String READ_ONLY_MODE = "ops.read_only_mode";
  public static final String DISABLED_FEATURES = "ops.disabled_features";
  public static final String FORCE_UPDATE_MODE = "app.force_update_mode";
  public static final String MIN_VERSION_PREFIX = "app.min_version.";

  public static final List<String> PLATFORMS =
      List.of("customer_ios", "customer_android", "customer_web");

  /** Turning one of these off is never gated (no change request, no step-up). */
  public static final Set<String> KILL_SWITCHES =
      Set.of(
          "checkout.enabled",
          "payments.enabled",
          "ads.enabled",
          "ai.enabled",
          "notify.push.enabled",
          "notify.alimtalk.enabled",
          "sms.enabled");

  private OpsKeys() {}

  public static boolean isKillSwitch(String key) {
    return KILL_SWITCHES.contains(key);
  }

  public static boolean isMinVersion(String key) {
    return key.startsWith(MIN_VERSION_PREFIX)
        && PLATFORMS.contains(key.substring(MIN_VERSION_PREFIX.length()));
  }

  /** True for every key the ops admin API may write. */
  public static boolean isManaged(String key) {
    return key.startsWith("ops.")
        || FORCE_UPDATE_MODE.equals(key)
        || isMinVersion(key)
        || isKillSwitch(key);
  }
}
