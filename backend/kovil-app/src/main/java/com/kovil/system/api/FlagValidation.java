package com.kovil.system.api;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Role;
import com.kovil.system.api.AdminFlagDtos.FlagUpdate;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;

/**
 * Input validation for feature flag admin writes; kept out of the controller (ArchitectureTest).
 */
final class FlagValidation {

  private static final String KEY_PATTERN = "^[a-z][a-z0-9_]*(\\.[a-z0-9_]+)+$";
  private static final String LOCALE_PATTERN = "^[a-z]{2}(-[A-Za-z0-9]{2,8})*$";
  private static final Set<String> ROLE_NAMES =
      Arrays.stream(Role.values()).map(Enum::name).collect(Collectors.toSet());
  private static final int MAX_PCT = 100;

  private FlagValidation() {}

  static void requireKey(String key) {
    if (!key.matches(KEY_PATTERN)) {
      throw invalid("invalid flag key");
    }
  }

  static void validate(FlagUpdate body) {
    if (body.enabled() == null || body.killSwitch() == null || body.rolloutPct() == null) {
      throw invalid("enabled, rolloutPct and killSwitch required");
    }
    if (body.rolloutPct() < 0 || body.rolloutPct() > MAX_PCT) {
      throw invalid("rolloutPct must be 0-100");
    }
    if (body.targetRoles() == null || body.targetLocales() == null) {
      throw invalid("targetRoles and targetLocales required (empty = everyone)");
    }
    if (body.targetRoles().stream().anyMatch(r -> r == null || !ROLE_NAMES.contains(r))) {
      throw invalid("unknown role in targetRoles");
    }
    if (body.targetLocales().stream().anyMatch(l -> l == null || !l.matches(LOCALE_PATTERN))) {
      throw invalid("invalid locale in targetLocales");
    }
  }

  private static ProblemException invalid(String detail) {
    return new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", detail);
  }
}
