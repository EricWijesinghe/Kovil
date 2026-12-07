package com.kovil.auth.internal;

import org.springframework.stereotype.Component;

/**
 * shortcut: accepts every token, so the bot check is off. Replace with the Siteverify call (T01-05)
 * before any public launch.
 */
@Component
class PermissiveTurnstileVerifier implements TurnstileVerifier {

  @Override
  public void verify(String token, String ip) {
    // Intentionally empty until the Siteverify adapter exists.
  }
}
