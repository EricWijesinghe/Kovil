package com.kovil.integration.toss;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/** Fails startup when a Toss key class does not match the environment (ADR-031). */
@Configuration
@EnableConfigurationProperties(TossProperties.class)
class TossConfig {

  static final String PROD_PROFILE = "prod";

  TossConfig(TossProperties properties, Environment environment) {
    checkKeyEnvironment(
        properties.secretKey(), environment.acceptsProfiles(Profiles.of(PROD_PROFILE)));
  }

  static void checkKeyEnvironment(String secretKey, boolean prod) {
    if (secretKey.isEmpty()) {
      return;
    }
    boolean liveKey = secretKey.startsWith("live_");
    if (prod && !liveKey) {
      throw new IllegalStateException("prod requires a live Toss secret key");
    }
    if (!prod && liveKey) {
      throw new IllegalStateException("live Toss secret key is allowed only in prod");
    }
  }
}
