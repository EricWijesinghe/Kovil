package com.kovil.system;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.registry.SettingSpec;
import com.kovil.system.registry.SettingSpec.DangerDirection;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;

/** Guards for critical settings: DEVELOPER only, then step-up. Also classifies a change. */
final class CriticalGuard {

  private CriticalGuard() {}

  static void require(Actor actor, StepUpVerifier stepUp, String stepUpToken) {
    if (!actor.hasRole(Role.DEVELOPER)) {
      throw new ProblemException(
          HttpStatus.FORBIDDEN,
          ProblemException.AUTH_FORBIDDEN,
          "critical settings: DEVELOPER only");
    }
    requireStepUp(actor, stepUp, stepUpToken);
  }

  /** Dangerous-direction changes by any editor need a fresh step-up, nothing more. */
  static void requireStepUp(Actor actor, StepUpVerifier stepUp, String stepUpToken) {
    if (!stepUp.consume(actor, stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED, ProblemException.STEP_UP_REQUIRED, "step-up required");
    }
  }

  /** True when one of the actor's roles is in the spec's editor set. */
  static boolean canEdit(Actor actor, SettingSpec spec) {
    return actor.roles().stream().anyMatch(spec.editors()::contains);
  }

  /**
   * A change goes through change_request when the key is critical, or when a tightenOnly key would
   * move past its compiled default in the danger direction.
   */
  static boolean forcesChangeRequest(SettingSpec spec, JsonNode value) {
    return spec.critical()
        || (spec.tightenOnly() && movesDangerously(spec, spec.defaultValue(), value));
  }

  /**
   * True when moving from {@code from} to {@code to} goes the dangerous way. Numbers compare by
   * value, booleans by true/false, anything else counts as dangerous when it changes.
   */
  static boolean movesDangerously(SettingSpec spec, JsonNode from, JsonNode to) {
    DangerDirection dir = spec.dangerDirection();
    if (dir == DangerDirection.NONE || from.equals(to)) {
      return false;
    }
    if (from.isNumber() && to.isNumber()) {
      return dir == DangerDirection.UP
          ? to.decimalValue().compareTo(from.decimalValue()) > 0
          : to.decimalValue().compareTo(from.decimalValue()) < 0;
    }
    if (from.isBoolean() && to.isBoolean()) {
      return to.booleanValue() == (dir == DangerDirection.UP);
    }
    return true;
  }
}
