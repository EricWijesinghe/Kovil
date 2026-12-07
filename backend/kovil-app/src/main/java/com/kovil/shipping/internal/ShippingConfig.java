package com.kovil.shipping.internal;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on the tracking poller and the auto-confirmation job for this module. */
@Configuration
@EnableScheduling
class ShippingConfig {}
