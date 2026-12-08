package com.kovil.boot;

import org.springframework.test.context.ActiveProfiles;

/** Boots the application under the {@code prod} profile. */
@ActiveProfiles("prod")
class ProdBootSmokeIT extends BootSmokeSupport {}
