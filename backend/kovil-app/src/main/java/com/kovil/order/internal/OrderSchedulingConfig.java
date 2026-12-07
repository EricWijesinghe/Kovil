package com.kovil.order.internal;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on the hold-expiry scan. */
@Configuration
@EnableScheduling
class OrderSchedulingConfig {}
