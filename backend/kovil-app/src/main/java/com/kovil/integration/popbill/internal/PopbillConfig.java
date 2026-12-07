package com.kovil.integration.popbill.internal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(PopbillProperties.class)
class PopbillConfig {}
