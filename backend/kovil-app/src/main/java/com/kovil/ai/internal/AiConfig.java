package com.kovil.ai.internal;

import com.kovil.ai.api.AiProvider;
import com.kovil.shared.http.OutboundTimeouts;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
class AiConfig {

  @Bean
  @ConditionalOnProperty(prefix = "kovil.ai", name = "enabled", havingValue = "true")
  BedrockRuntimeClient bedrockRuntimeClient(AiProperties props) {
    return BedrockRuntimeClient.builder()
        .region(Region.of(props.region()))
        .overrideConfiguration(OutboundTimeouts.sdk(OutboundTimeouts.SDK_TRANSFER_ATTEMPT))
        .build();
  }

  @Bean
  @ConditionalOnProperty(prefix = "kovil.ai", name = "enabled", havingValue = "true")
  AiProvider bedrockAiProvider(BedrockRuntimeClient client, AiProperties props) {
    return new BedrockAiProvider(client, props, JsonMapper.builder().build());
  }

  @Bean
  @ConditionalOnMissingBean(AiProvider.class)
  AiProvider noopAiProvider() {
    return new NoopAiProvider();
  }
}
