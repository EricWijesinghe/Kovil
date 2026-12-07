package com.kovil.integration.tosspayout.internal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(TossPayoutProperties.class)
class TossPayoutConfig {}
