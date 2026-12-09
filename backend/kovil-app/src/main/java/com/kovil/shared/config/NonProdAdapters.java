package com.kovil.shared.config;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/** Stops startup when a mock or fake adapter is selected under the prod profile. */
public final class NonProdAdapters {

  private static final Profiles PROD = Profiles.of("prod");

  private NonProdAdapters() {}

  public static void refuseInProd(Environment environment, String adapter) {
    if (environment.acceptsProfiles(PROD)) {
      throw new IllegalStateException(adapter + " is test or stg only and must not start in prod");
    }
  }
}
