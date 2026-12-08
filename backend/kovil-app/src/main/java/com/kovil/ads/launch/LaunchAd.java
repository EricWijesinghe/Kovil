package com.kovil.ads.launch;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** An active launch creative with its targeting. Empty locale or platform sets mean "everyone". */
public record LaunchAd(
    UUID id,
    String mediaKind,
    String mediaUrl,
    String ctaDeepLink,
    Set<String> locales,
    Set<String> platforms,
    String audience,
    int priority,
    String minAppVersion,
    Instant startsAt,
    Instant endsAt) {}
