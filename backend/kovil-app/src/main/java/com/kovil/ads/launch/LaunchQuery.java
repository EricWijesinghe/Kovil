package com.kovil.ads.launch;

import java.time.Instant;

/** Device context for one launch-ad request, already validated at the HTTP boundary. */
public record LaunchQuery(
    String locale, String platform, String appVersion, String deviceId, Instant installedAt) {}
