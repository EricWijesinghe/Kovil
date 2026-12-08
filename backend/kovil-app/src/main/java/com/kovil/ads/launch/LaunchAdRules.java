package com.kovil.ads.launch;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Pure eligibility and ranking for launch ads. No I/O, so every rule is unit-testable. */
final class LaunchAdRules {

  /** An install younger than this counts as a NEW audience. */
  static final Duration NEW_AUDIENCE_WINDOW = Duration.ofDays(7);

  private LaunchAdRules() {}

  /** Highest priority eligible ad; ties keep the repository order (oldest first). */
  static Optional<LaunchAd> pick(
      List<LaunchAd> ads, LaunchQuery query, Instant now, int shownToday, int maxPerDay) {
    if (shownToday >= maxPerDay) {
      return Optional.empty();
    }
    return ads.stream()
        .filter(ad -> eligible(ad, query, now))
        .max(Comparator.comparingInt(LaunchAd::priority));
  }

  static boolean eligible(LaunchAd ad, LaunchQuery query, Instant now) {
    return inWindow(ad, now)
        && matchesLocale(ad.locales(), query.locale())
        && matchesSet(ad.platforms(), query.platform())
        && matchesAudience(ad.audience(), query.installedAt(), now)
        && meetsMinVersion(ad.minAppVersion(), query.appVersion());
  }

  private static boolean inWindow(LaunchAd ad, Instant now) {
    return !now.isBefore(ad.startsAt()) && now.isBefore(ad.endsAt());
  }

  /** Matches on language only, so an ad for "ko" serves "ko-KR". */
  static boolean matchesLocale(Set<String> locales, String locale) {
    if (locales.isEmpty()) {
      return true;
    }
    String language = locale.split("-")[0];
    return locales.stream().anyMatch(l -> l.equalsIgnoreCase(language));
  }

  private static boolean matchesSet(Set<String> allowed, String value) {
    return allowed.isEmpty() || value != null && allowed.contains(value);
  }

  static boolean matchesAudience(String audience, Instant installedAt, Instant now) {
    boolean isNew = installedAt.plus(NEW_AUDIENCE_WINDOW).isAfter(now);
    return switch (audience) {
      case "NEW" -> isNew;
      case "RETURNING" -> !isNew;
      default -> true;
    };
  }

  /** Missing app version never passes a minimum. Compares dotted numerics, missing parts as 0. */
  static boolean meetsMinVersion(String minVersion, String appVersion) {
    if (minVersion == null) {
      return true;
    }
    return appVersion != null && compareVersions(appVersion, minVersion) >= 0;
  }

  static int compareVersions(String a, String b) {
    String[] left = a.split("\\.");
    String[] right = b.split("\\.");
    for (int i = 0; i < Math.max(left.length, right.length); i++) {
      int diff = part(left, i) - part(right, i);
      if (diff != 0) {
        return diff;
      }
    }
    return 0;
  }

  private static int part(String[] parts, int index) {
    return index < parts.length ? Integer.parseInt(parts[index]) : 0;
  }
}
