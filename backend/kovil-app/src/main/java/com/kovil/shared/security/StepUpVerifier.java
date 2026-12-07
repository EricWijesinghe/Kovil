package com.kovil.shared.security;

/**
 * Proof of a fresh re-authentication (TOTP now, passkey later) for critical writes. The token is an
 * opaque value the client sends in {@link #HEADER}; it must belong to the actor and be unexpired.
 */
public interface StepUpVerifier {

  String HEADER = "X-Step-Up-Token";

  boolean isSatisfied(Actor actor, String token);
}
