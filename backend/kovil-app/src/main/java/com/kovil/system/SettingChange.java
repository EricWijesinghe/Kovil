package com.kovil.system;

import com.kovil.system.registry.SettingSpec;
import tools.jackson.databind.JsonNode;

/**
 * One planned write. {@code oldStored}/{@code newStored} are the stored row values (newStored is
 * JSON null for a reset). {@code oldEffective}/{@code newEffective} are what readers see.
 */
public record SettingChange(
    SettingSpec spec,
    JsonNode oldStored,
    JsonNode newStored,
    JsonNode oldEffective,
    JsonNode newEffective,
    boolean critical,
    boolean dangerous) {

  public String key() {
    return spec.key();
  }
}
