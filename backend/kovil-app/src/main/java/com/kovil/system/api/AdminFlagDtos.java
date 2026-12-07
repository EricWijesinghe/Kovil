package com.kovil.system.api;

import com.kovil.system.FeatureFlag;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Wire shapes for the DEVELOPER flag admin API. */
final class AdminFlagDtos {

  private AdminFlagDtos() {}

  record FlagResponse(
      String key,
      boolean enabled,
      int rolloutPct,
      List<String> targetRoles,
      List<String> targetLocales,
      boolean killSwitch,
      Instant updatedAt,
      UUID updatedBy) {

    static FlagResponse of(FeatureFlag f) {
      return new FlagResponse(
          f.key(),
          f.enabled(),
          f.rolloutPct(),
          f.targetRoles(),
          f.targetLocales(),
          f.killSwitch(),
          f.updatedAt(),
          f.updatedBy());
    }
  }

  /** Full replacement of the flag's settings. Nulls fail validation. */
  record FlagUpdate(
      Boolean enabled,
      Integer rolloutPct,
      List<String> targetRoles,
      List<String> targetLocales,
      Boolean killSwitch) {}
}
