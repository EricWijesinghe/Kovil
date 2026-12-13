package com.kovil.translation.internal;

import com.kovil.shared.config.NonProdAdapters;
import com.kovil.system.api.IntegrationCredentials;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableConfigurationProperties(TranslationProperties.class)
class TranslationConfig {

  /**
   * "none" (default): the developer console picks the vendor (DeepL or Google) and key at runtime;
   * dormant until both are set. "fake" is for tests and local dev only.
   */
  @Bean
  TranslationProvider translationProvider(
      TranslationProperties props,
      Environment environment,
      IntegrationCredentials credentials,
      ObjectMapper json,
      @Value("${kovil.translation.deepl-base-url:}") String deeplBase,
      @Value("${kovil.translation.google-base-url:}") String googleBase) {
    return switch (props.provider()) {
      case "fake" -> {
        NonProdAdapters.refuseInProd(environment, "fake translation provider");
        yield new FakeTranslationProvider();
      }
      case "none" -> new ConsoleTranslationProvider(credentials, json, deeplBase, googleBase);
      default -> throw new IllegalStateException("kovil.translation.provider must be fake or none");
    };
  }

  @Bean
  TranslationApi translationApi(TranslationProvider provider) {
    return new DefaultTranslationApi(provider, new TranslationCache());
  }
}
