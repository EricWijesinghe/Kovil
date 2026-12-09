package com.kovil.translation.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Translation settings. provider: none (default, dormant until a vendor is approved) or fake (tests
 * and local dev only; tags text with the locale).
 */
@ConfigurationProperties("kovil.translation")
public record TranslationProperties(String provider) {

  static final String DEFAULT_PROVIDER = "none";

  public TranslationProperties {
    provider = provider == null || provider.isBlank() ? DEFAULT_PROVIDER : provider;
  }
}
