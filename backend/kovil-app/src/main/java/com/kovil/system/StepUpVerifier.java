package com.kovil.system;

import com.kovil.shared.security.Actor;

/**
 * Step-up proof (passkey within 5 min) for critical writes. Real implementation arrives with
 * auth.passkey.
 */
public interface StepUpVerifier {

  boolean isSatisfied(Actor actor);
}
