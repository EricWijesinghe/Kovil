package com.kovil.security;

import com.kovil.rbac.Capability;
import com.kovil.rbac.CapabilityRow;
import com.kovil.rbac.DangerDirection;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Write gate for one setting. Callers without write access get a plain 403 and are never prompted.
 * Callers who may write, but need a fresh re-auth, get 403 {@code stepup_required}.
 */
@Component
public class StepUpGate {

  static final String STEP_UP_CODE = "stepup_required";

  private final StepUpVerifier verifier;

  public StepUpGate(StepUpVerifier verifier) {
    this.verifier = verifier;
  }

  public void enforce(
      Actor actor, CapabilityRow row, JsonNode oldValue, JsonNode newValue, String token) {
    Capability cell = row.capabilityFor(actor.roles());
    if (!cell.write()) {
      throw ProblemException.forbidden("setting not writable by caller");
    }
    if (!needsStepUp(row, oldValue, newValue)) {
      return;
    }
    if (!verifier.consume(actor, token)) {
      throw new ProblemException(HttpStatus.FORBIDDEN, STEP_UP_CODE, "step-up required");
    }
  }

  static boolean needsStepUp(CapabilityRow row, JsonNode oldValue, JsonNode newValue) {
    return row.critical() || movesDangerously(row.danger(), oldValue, newValue);
  }

  /** Numeric moves only. A non-numeric value has no direction, so it is never gated by one. */
  static boolean movesDangerously(DangerDirection direction, JsonNode oldValue, JsonNode newValue) {
    if (direction == DangerDirection.NONE || !isNumber(oldValue) || !isNumber(newValue)) {
      return false;
    }
    int delta = newValue.decimalValue().compareTo(oldValue.decimalValue());
    return direction == DangerDirection.UP ? delta > 0 : delta < 0;
  }

  private static boolean isNumber(JsonNode node) {
    return node != null && node.isNumber();
  }
}
