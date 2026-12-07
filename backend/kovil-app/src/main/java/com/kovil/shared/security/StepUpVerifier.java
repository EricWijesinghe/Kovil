package com.kovil.shared.security;

/**
 * Proof of a fresh re-authentication (TOTP now, passkey later) for critical writes. The token is an
 * opaque value the client sends in {@link #HEADER}; it must belong to the actor and be unexpired.
 */
public interface StepUpVerifier {

  String HEADER = "X-Step-Up-Token";

  /**
   * Spends the token: true only for a live token bound to the actor that has not been used before.
   * Each critical write needs its own fresh token, so a replayed token is refused.
   */
  boolean consume(Actor actor, String token);
}
