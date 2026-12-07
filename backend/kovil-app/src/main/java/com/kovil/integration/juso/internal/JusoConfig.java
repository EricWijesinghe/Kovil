package com.kovil.integration.juso.internal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(JusoProperties.class)
class JusoConfig {}
