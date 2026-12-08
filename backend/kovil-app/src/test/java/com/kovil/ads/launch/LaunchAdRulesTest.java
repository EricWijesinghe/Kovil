package com.kovil.ads.launch;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LaunchAdRulesTest {

  private static final Instant NOW = Instant.parse("2026-06-01T00:00:00Z");
  private static final Instant OLD_INSTALL = NOW.minusSeconds(60L * 60 * 24 * 90);
  private static final Instant NEW_INSTALL = NOW.minusSeconds(60L * 60 * 24);

  private static LaunchAd ad(int priority, Set<String> locales, Set<String> platforms) {
    return new LaunchAd(
        UUID.randomUUID(),
        "IMAGE",
        "https://cdn.example.com/a.png",
        "kovil://deals",
        locales,
        platforms,
        "ALL",
        priority,
        null,
        NOW.minusSeconds(3600),
        NOW.plusSeconds(3600));
  }

  private static LaunchQuery query(String locale, String platform, Instant installedAt) {
    return new LaunchQuery(locale, platform, "1.4.0", UUID.randomUUID().toString(), installedAt);
  }

  @Test
  void picksHighestPriorityEligibleAd() {
    LaunchAd low = ad(1, Set.of(), Set.of());
    LaunchAd high = ad(9, Set.of(), Set.of());

    Optional<LaunchAd> picked =
        LaunchAdRules.pick(List.of(low, high), query("ko-KR", "IOS", OLD_INSTALL), NOW, 0, 1);

    assertThat(picked).contains(high);
  }

  @Test
  void returnsNothingWhenDailyCapReached() {
    LaunchAd only = ad(0, Set.of(), Set.of());

    Optional<LaunchAd> picked =
        LaunchAdRules.pick(List.of(only), query("ko", "IOS", OLD_INSTALL), NOW, 1, 1);

    assertThat(picked).isEmpty();
  }

  @Test
  void matchesLanguageOnlyForLocaleTargets() {
    LaunchAd korean = ad(0, Set.of("ko"), Set.of());

    assertThat(LaunchAdRules.eligible(korean, query("ko-KR", "ANDROID", OLD_INSTALL), NOW))
        .isTrue();
    assertThat(LaunchAdRules.eligible(korean, query("en-US", "ANDROID", OLD_INSTALL), NOW))
        .isFalse();
  }

  @Test
  void filtersByPlatformWhenTargeted() {
    LaunchAd iosOnly = ad(0, Set.of(), Set.of("IOS"));

    assertThat(LaunchAdRules.eligible(iosOnly, query("ko", "ANDROID", OLD_INSTALL), NOW)).isFalse();
  }

  @Test
  void splitsNewAndReturningAudiences() {
    assertThat(LaunchAdRules.matchesAudience("NEW", NEW_INSTALL, NOW)).isTrue();
    assertThat(LaunchAdRules.matchesAudience("NEW", OLD_INSTALL, NOW)).isFalse();
    assertThat(LaunchAdRules.matchesAudience("RETURNING", OLD_INSTALL, NOW)).isTrue();
  }

  @Test
  void rejectsOutsideFlightWindow() {
    LaunchAd expired =
        new LaunchAd(
            UUID.randomUUID(),
            "IMAGE",
            "https://cdn.example.com/a.png",
            null,
            Set.of(),
            Set.of(),
            "ALL",
            0,
            null,
            NOW.minusSeconds(7200),
            NOW.minusSeconds(1));

    assertThat(LaunchAdRules.eligible(expired, query("ko", "WEB", OLD_INSTALL), NOW)).isFalse();
  }

  @Test
  void enforcesMinimumAppVersionNumerically() {
    assertThat(LaunchAdRules.meetsMinVersion("1.10", "1.9.9")).isFalse();
    assertThat(LaunchAdRules.meetsMinVersion("1.4", "1.4.0")).isTrue();
    assertThat(LaunchAdRules.meetsMinVersion("1.4", null)).isFalse();
    assertThat(LaunchAdRules.meetsMinVersion(null, null)).isTrue();
  }
}
