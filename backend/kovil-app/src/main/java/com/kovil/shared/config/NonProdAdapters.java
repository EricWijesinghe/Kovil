package com.kovil.shared.config;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/** Stops startup when a mock, fake or test-only switch is selected where it must not run. */
public final class NonProdAdapters {

  private static final Profiles PROD = Profiles.of("prod");

  /** Profiles where test-only switches may run. Anything else (prod, uat, unnamed) is refused. */
  private static final Profiles TEST_ONLY = Profiles.of("stg", "dev", "test");

  private NonProdAdapters() {}

  public static void refuseInProd(Environment environment, String adapter) {
    if (environment.acceptsProfiles(PROD)) {
      throw new IllegalStateException(adapter + " is test or stg only and must not start in prod");
    }
  }

  /**
   * Allow-list guard for test-only switches: startup fails unless stg, dev or test is active, and
   * always under prod (even if stg is also listed).
   */
  public static void requireTestProfile(Environment environment, String adapter) {
    refuseInProd(environment, adapter);
    if (!environment.acceptsProfiles(TEST_ONLY)) {
      throw new IllegalStateException(
          adapter + " runs only under the stg, dev or test profile, never prod or uat");
    }
  }
}
