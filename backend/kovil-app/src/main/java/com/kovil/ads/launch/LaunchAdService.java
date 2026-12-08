package com.kovil.ads.launch;

import com.kovil.system.SettingsService;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Chooses at most one launch creative for a device, honouring settings and the daily cap. */
@Service
public class LaunchAdService {

  /** Active creatives change rarely; a short snapshot keeps the public endpoint off the database. */
  static final Duration CATALOG_TTL = Duration.ofSeconds(60);
  static final Duration DAY = Duration.ofHours(24);

  private final LaunchAdRepository repository;
  private final SettingsService settings;
  private volatile Snapshot snapshot = new Snapshot(Instant.EPOCH, List.of());

  public LaunchAdService(LaunchAdRepository repository, SettingsService settings) {
    this.repository = repository;
    this.settings = settings;
  }

  public Optional<Decision> serve(LaunchQuery query, Instant now) {
    if (!settings.resolveBool("ads.launch.enabled")) {
      return Optional.empty();
    }
    Duration quiet = Duration.ofHours(settings.resolveLong("ads.launch.quiet_period_hours"));
    if (query.installedAt().plus(quiet).isAfter(now)) {
      return Optional.empty();
    }
    int shown = repository.countImpressionsSince(query.deviceId(), now.minus(DAY));
    int maxPerDay = (int) settings.resolveLong("ads.launch.max_per_day");
    return LaunchAdRules.pick(catalog(now), query, now, shown, maxPerDay)
        .map(
            ad ->
                new Decision(
                    ad, (int) settings.resolveLong("ads.launch.skip_after_seconds")));
  }

  /** Records skip, close, click or impression. Returns false when the creative is unknown. */
  public boolean recordEvent(UUID adId, String deviceId, String kind) {
    return repository.recordEvent(adId, deviceId, kind);
  }

  private List<LaunchAd> catalog(Instant now) {
    Snapshot current = snapshot;
    if (now.isAfter(current.takenAt().plus(CATALOG_TTL))) {
      current = new Snapshot(now, repository.findActive());
      snapshot = current;
    }
    return current.ads();
  }

  /** The one creative to show plus the seconds before its skip button enables. */
  public record Decision(LaunchAd ad, int countdownSeconds) {}

  private record Snapshot(Instant takenAt, List<LaunchAd> ads) {}
}
