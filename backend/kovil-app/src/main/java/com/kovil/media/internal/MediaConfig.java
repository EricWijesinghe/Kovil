package com.kovil.media.internal;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Picks the object store by kovil.media.provider. Unset or none fails closed (503). */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(MediaProperties.class)
class MediaConfig {

  @Bean
  @ConditionalOnProperty(prefix = "kovil.media", name = "provider", havingValue = "s3")
  ObjectStorage s3ObjectStorage(MediaProperties props) {
    return S3ObjectStorage.create(props);
  }

  @Bean
  @ConditionalOnProperty(
      prefix = "kovil.media",
      name = "provider",
      havingValue = "none",
      matchIfMissing = true)
  ObjectStorage unconfiguredObjectStorage() {
    return new UnconfiguredStorage();
  }

  @Bean
  @ConditionalOnMissingBean(MalwareScanner.class)
  MalwareScanner noopMalwareScanner() {
    return new NoopMalwareScanner();
  }
}
