package com.kovil.system.api;

import dev.openfeature.sdk.Client;
import org.springframework.stereotype.Component;

/**
 * Public entry point for other modules. Unknown or unreadable flags evaluate to false (fail
 * closed); a kill switch forces false regardless of rollout.
 */
@Component
public class FeatureFlags {

  private final Client client;

  FeatureFlags(Client client) {
    this.client = client;
  }

  public boolean isEnabled(String key, FlagSubject subject) {
    return client.getBooleanValue(key, false, subject.toContext());
  }
}
