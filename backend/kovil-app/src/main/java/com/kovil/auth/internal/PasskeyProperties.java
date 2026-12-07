package com.kovil.auth.internal;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Passkey (WebAuthn) settings. Off by default (flag auth.passkey). When enabled, the RP ID and at
 * least one origin are mandatory, so a misconfigured deployment fails at startup instead of
 * accepting assertions for the wrong site.
 */
@ConfigurationProperties("kovil.auth.passkey")
public record PasskeyProperties(boolean enabled, String rpId, List<String> origins) {

  public PasskeyProperties {
    origins =
        origins == null
            ? List.of()
            : origins.stream().filter(o -> o != null && !o.isBlank()).map(String::strip).toList();
    if (enabled && (rpId == null || rpId.isBlank() || origins.isEmpty())) {
      throw new IllegalStateException(
          "kovil.auth.passkey.rp-id and kovil.auth.passkey.origins are required when enabled");
    }
  }
}
