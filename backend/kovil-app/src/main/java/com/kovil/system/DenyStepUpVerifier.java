package com.kovil.system;

import com.kovil.shared.security.Actor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

/** Fallback until auth.passkey ships: critical writes return 412 STEP_UP_REQUIRED (openapi). */
@Component
@ConditionalOnMissingBean(StepUpVerifier.class)
class DenyStepUpVerifier implements StepUpVerifier {

  @Override
  public boolean isSatisfied(Actor actor) {
    return false;
  }
}
