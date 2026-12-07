package com.kovil.catalog.internal;

import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class SemanticSearchConfig {

  /** Default until the ai module configures an embedding adapter: no vectors, pure FTS. */
  @Bean
  @ConditionalOnMissingBean(QueryEmbedder.class)
  QueryEmbedder noopQueryEmbedder() {
    return text -> Optional.empty();
  }
}
