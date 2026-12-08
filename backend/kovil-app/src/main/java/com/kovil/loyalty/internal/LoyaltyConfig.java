package com.kovil.loyalty.internal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(LoyaltyPointsProperties.class)
class LoyaltyConfig {}
