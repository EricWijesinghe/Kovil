package com.kovil.system.ops;

import com.kovil.system.ops.ConfirmPolicy.DangerDirection;
import tools.jackson.databind.JsonNode;

/**
 * Server-computed confirm payload for one proposed change. The console shows it; a dangerous,
 * non-kill-off write must be resent with confirm=true. installsBelowFloor is null when unmeasured.
 */
public record ConfirmData(
    String key,
    JsonNode oldValue,
    JsonNode newValue,
    boolean critical,
    DangerDirection dangerDirection,
    boolean killSwitch,
    boolean requiresChangeRequest,
    boolean requiresStepUp,
    Long installsBelowFloor) {

  public boolean dangerous() {
    return dangerDirection != DangerDirection.NONE;
  }
}
