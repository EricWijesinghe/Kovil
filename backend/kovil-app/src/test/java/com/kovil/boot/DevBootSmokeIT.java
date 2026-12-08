package com.kovil.boot;

import org.springframework.test.context.ActiveProfiles;

/** Boots the application under the {@code dev} profile. */
@ActiveProfiles("dev")
class DevBootSmokeIT extends BootSmokeSupport {}
