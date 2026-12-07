package com.kovil.auth.internal;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Local profile only: HIBP is not called. Other profiles use HibpBreachedPasswordChecker. */
@Component
@Profile("local")
class NoBreachCheck implements BreachedPasswordChecker {

  @Override
  public boolean isBreached(String password) {
    return false;
  }
}
