package com.kovil.rbac;

import java.util.Map;

/** What one caller may do with one setting key. */
public record Capability(boolean read, boolean write, boolean stepUp, boolean changeRequest) {

  /** Wire shape of GET /v1/me/capabilities cells. */
  public Map<String, Boolean> toMap() {
    return Map.of(
        "read", read,
        "write", write,
        "step_up", stepUp,
        "change_request", changeRequest);
  }
}
