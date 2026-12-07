package com.kovil.system.ops;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Role;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;

/** Type and range checks for ops writes. Runs before any critical-path routing. */
final class OpsValidation {

  private static final int MESSAGE_MAX = 200;
  private static final String FEATURE_KEY_PATTERN = "^[a-z][a-z0-9_]*(\\.[a-z0-9_]+)+$";
  private static final Set<String> ROLE_NAMES =
      Arrays.stream(Role.values()).map(Enum::name).collect(Collectors.toSet());

  private OpsValidation() {}

  static void validate(String key, JsonNode value) {
    if (value == null || value.isMissingNode() || value.isNull()) {
      throw invalid("value required");
    }
    if (!OpsKeys.isManaged(key)) {
      throw invalid("not an ops key");
    }
    if (OpsKeys.isKillSwitch(key)
        || OpsKeys.MAINTENANCE_ON.equals(key)
        || OpsKeys.READ_ONLY_MODE.equals(key)) {
      requireType(value.isBoolean(), "boolean value required");
    } else if (OpsKeys.MAINTENANCE_MESSAGE.equals(key)) {
      requireType(value.isString() && value.asString().length() <= MESSAGE_MAX, "text, max 200");
    } else if (OpsKeys.MAINTENANCE_ALLOW_ROLES.equals(key)) {
      requireType(allNames(value, ROLE_NAMES), "array of role names");
    } else if (OpsKeys.DISABLED_FEATURES.equals(key)) {
      requireType(allNames(value, null), "array of feature keys");
    } else if (OpsKeys.isMinVersion(key)) {
      requireType(value.isString() && VersionGate.isSemver(value.asString()), "semver required");
    } else if (OpsKeys.FORCE_UPDATE_MODE.equals(key)) {
      requireType(
          value.isString() && Set.of("soft", "hard").contains(value.asString()), "soft or hard");
    }
  }

  /** Every element is a string. When allowed is non-null, every element must be in it. */
  private static boolean allNames(JsonNode value, Set<String> allowed) {
    if (!value.isArray()) {
      return false;
    }
    for (JsonNode item : value) {
      if (!item.isString()) {
        return false;
      }
      if (allowed == null) {
        if (!item.asString().matches(FEATURE_KEY_PATTERN)) {
          return false;
        }
      } else if (!allowed.contains(item.asString())) {
        return false;
      }
    }
    return true;
  }

  private static void requireType(boolean ok, String detail) {
    if (!ok) {
      throw invalid(detail);
    }
  }

  private static ProblemException invalid(String detail) {
    return new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", detail);
  }
}
