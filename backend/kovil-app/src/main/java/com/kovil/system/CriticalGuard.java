package com.kovil.system;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import org.springframework.http.HttpStatus;

/** Guards for critical settings: DEVELOPER only, then step-up. */
final class CriticalGuard {

  private CriticalGuard() {}

  static void require(Actor actor, StepUpVerifier stepUp, String stepUpToken) {
    if (!actor.hasRole(Role.DEVELOPER)) {
      throw new ProblemException(
          HttpStatus.FORBIDDEN,
          ProblemException.AUTH_FORBIDDEN,
          "critical settings: DEVELOPER only");
    }
    if (!stepUp.isSatisfied(actor, stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED, ProblemException.STEP_UP_REQUIRED, "step-up required");
    }
  }
}
