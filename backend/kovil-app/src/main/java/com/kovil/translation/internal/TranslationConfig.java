package com.kovil.translation.internal;

import com.kovil.shared.config.NonProdAdapters;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
@EnableConfigurationProperties(TranslationProperties.class)
class TranslationConfig {

  /** shortcut: no vendor adapter yet (owner-gated, ADR-045); add a case per vendor here. */
  @Bean
  TranslationProvider translationProvider(TranslationProperties props, Environment environment) {
    return switch (props.provider()) {
      case "fake" -> {
        NonProdAdapters.refuseInProd(environment, "fake translation provider");
        yield new FakeTranslationProvider();
      }
      case "none" -> new NoTranslationProvider();
      default -> throw new IllegalStateException("kovil.translation.provider must be fake or none");
    };
  }

  @Bean
  TranslationApi translationApi(TranslationProvider provider, TranslationUsageRecorder usage) {
    return new DefaultTranslationApi(provider, new TranslationCache(), usage::record);
  }
}
