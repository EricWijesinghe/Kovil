package com.kovil.integration.carrier.internal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(DeliveryTrackerProperties.class)
class DeliveryTrackerConfig {}
