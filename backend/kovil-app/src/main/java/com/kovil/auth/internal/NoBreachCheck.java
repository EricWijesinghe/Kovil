package com.kovil.auth.internal;

import org.springframework.stereotype.Component;

/**
 * shortcut: HIBP is not called, so no password is rejected as breached. Wire the k-anon client
 * (T01-01) before launch.
 */
@Component
class NoBreachCheck implements BreachedPasswordChecker {

  @Override
  public boolean isBreached(String password) {
    return false;
  }
}
