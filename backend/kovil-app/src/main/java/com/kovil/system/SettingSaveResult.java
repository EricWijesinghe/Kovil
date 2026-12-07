package com.kovil.system;

import com.kovil.system.registry.SettingSpec.Applies;
import com.kovil.system.registry.SettingSpec.DangerDirection;
import java.util.List;
import tools.jackson.databind.JsonNode;

/** Per-key outcome of a save. PREVIEW entries are a dry run and nothing was written. */
public record SettingSaveResult(boolean dryRun, List<Entry> changes) {

  public enum Outcome {
    PREVIEW,
    APPLIED,
    REQUESTED
  }

  public record Entry(
      String key,
      JsonNode oldValue,
      JsonNode newValue,
      DangerDirection dangerDirection,
      Applies applies,
      boolean critical,
      boolean dangerous,
      Outcome outcome,
      Integer version,
      ChangeRequest changeRequest) {}
}
