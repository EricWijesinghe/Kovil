package com.kovil.translation.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Translation settings. provider: fake (default, in-process) or none (dormant). */
@ConfigurationProperties("kovil.translation")
public record TranslationProperties(String provider) {

  static final String DEFAULT_PROVIDER = "fake";

  public TranslationProperties {
    provider = provider == null || provider.isBlank() ? DEFAULT_PROVIDER : provider;
  }
}
