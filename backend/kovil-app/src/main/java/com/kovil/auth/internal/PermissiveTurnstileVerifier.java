package com.kovil.auth.internal;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Local profile only: no Turnstile secret is available, so the bot check is skipped. */
@Component
@Profile("local")
class PermissiveTurnstileVerifier implements TurnstileVerifier {

  @Override
  public void verify(String token, String ip) {
    // Intentionally empty for local development.
  }
}
