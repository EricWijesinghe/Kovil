package com.kovil.notify.api;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Per-kind inbox toggles. Absent kinds are enabled. */
public final class KindPreferenceDtos {

  private KindPreferenceDtos() {}

  public record KindPreference(InboxKind kind, boolean enabled) {}

  public record KindPreferenceList(List<KindPreference> items) {}

  public record KindPreferenceUpdate(@NotNull Boolean enabled) {}
}
