package com.kovil.notify.internal;

import java.time.Instant;

/** One row of the consent history. {@code withdrawnAt} is null while the consent is active. */
record ConsentRecord(
    String kind, String version, String channel, Instant grantedAt, Instant withdrawnAt) {}
