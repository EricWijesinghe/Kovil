package com.kovil.system.ops;

import tools.jackson.databind.JsonNode;

/** Pure rules for dangerous direction and kill-switch routing (spec 1.6, 1.8, 2.17). */
public final class ConfirmPolicy {

  /** Direction of a change. NONE = not dangerous. */
  public enum DangerDirection {
    NONE,
    UP,
    DOWN
  }

  private static final String HARD = "hard";

  private ConfirmPolicy() {}

  public static DangerDirection direction(String key, JsonNode oldValue, JsonNode newValue) {
    if (OpsKeys.isMinVersion(key)) {
      return isSemverIncrease(oldValue, newValue) ? DangerDirection.UP : DangerDirection.NONE;
    }
    if (OpsKeys.isKillSwitch(key)) {
      return isTrue(oldValue) && isFalse(newValue) ? DangerDirection.DOWN : DangerDirection.NONE;
    }
    if (OpsKeys.FORCE_UPDATE_MODE.equals(key)) {
      boolean raised = newValue.isString() && HARD.equals(newValue.asString());
      boolean wasHard = oldValue.isString() && HARD.equals(oldValue.asString());
      return raised && !wasHard ? DangerDirection.UP : DangerDirection.NONE;
    }
    if (OpsKeys.MAINTENANCE_ALLOW_ROLES.equals(key)
        && oldValue.isArray()
        && newValue.isArray()
        && newValue.size() > oldValue.size()) {
      return DangerDirection.UP;
    }
    return DangerDirection.NONE;
  }

  /** A kill-switch turned off. Never gated: no change request, no step-up, no confirm. */
  public static boolean isKillOff(String key, JsonNode newValue) {
    return OpsKeys.isKillSwitch(key) && isFalse(newValue);
  }

  private static boolean isSemverIncrease(JsonNode oldValue, JsonNode newValue) {
    if (!oldValue.isString() || !newValue.isString()) {
      return false;
    }
    String before = oldValue.asString();
    String after = newValue.asString();
    return VersionGate.isSemver(before)
        && VersionGate.isSemver(after)
        && VersionGate.compare(after, before) > 0;
  }

  private static boolean isTrue(JsonNode node) {
    return node.isBoolean() && node.asBoolean();
  }

  private static boolean isFalse(JsonNode node) {
    return node.isBoolean() && !node.asBoolean();
  }
}
