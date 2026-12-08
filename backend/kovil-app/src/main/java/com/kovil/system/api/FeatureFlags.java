package com.kovil.system.api;

import com.kovil.system.ops.OpsSettingsReader;
import dev.openfeature.sdk.Client;
import org.springframework.stereotype.Component;

/**
 * Public entry point for other modules. Unknown or unreadable flags evaluate to false (fail
 * closed); a kill switch forces false regardless of rollout; ops.disabled_features forces false.
 */
@Component
public class FeatureFlags {

  private final Client client;
  private final OpsSettingsReader ops;

  FeatureFlags(Client client, OpsSettingsReader ops) {
    this.client = client;
    this.ops = ops;
  }

  public boolean isEnabled(String key, FlagSubject subject) {
    if (ops.current().disabledFeatures().contains(key)) {
      return false;
    }
    return client.getBooleanValue(key, false, subject.toContext());
  }
}
