package com.kovil.system;

import dev.openfeature.sdk.Client;
import dev.openfeature.sdk.OpenFeatureAPI;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Isolated OpenFeature API (not the global singleton) wired to the DB provider. */
@Configuration
class FeatureFlagConfig {

  @Bean
  OpenFeatureAPI openFeatureApi(FeatureFlagService flags) {
    OpenFeatureAPI api = OpenFeatureAPI.createIsolated();
    api.setProviderAndWait(new DbFeatureProvider(flags));
    return api;
  }

  @Bean
  Client featureFlagClient(OpenFeatureAPI api) {
    return api.getClient();
  }
}
