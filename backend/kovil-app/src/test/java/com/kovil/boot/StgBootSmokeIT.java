package com.kovil.boot;

import org.springframework.test.context.ActiveProfiles;

/** Boots the application under the {@code stg} profile. */
@ActiveProfiles("stg")
class StgBootSmokeIT extends BootSmokeSupport {}
