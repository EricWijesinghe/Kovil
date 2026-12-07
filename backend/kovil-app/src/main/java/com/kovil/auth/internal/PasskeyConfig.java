package com.kovil.auth.internal;

import com.github.benmanes.caffeine.cache.Ticker;
import com.webauthn4j.WebAuthnManager;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(PasskeyProperties.class)
class PasskeyConfig {

  /** "none" attestation only: the RP does not pin authenticator models (no MDS lookup). */
  @Bean
  WebAuthnManager webAuthnManager() {
    return WebAuthnManager.createNonStrictWebAuthnManager();
  }

  @Bean
  PasskeyChallenges passkeyChallenges() {
    return new PasskeyChallenges(Ticker.systemTicker());
  }
}
