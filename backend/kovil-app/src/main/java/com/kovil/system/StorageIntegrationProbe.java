package com.kovil.system;

import com.kovil.media.api.StorageHealth;
import com.kovil.system.api.IntegrationCredentials;
import com.kovil.system.api.IntegrationProbe;
import org.springframework.stereotype.Component;

/** Test connection for the {@code storage} vendor, over the media module's health check. */
@Component
class StorageIntegrationProbe implements IntegrationProbe {

  static final String VENDOR = "storage";

  private final StorageHealth health;
  private final IntegrationCredentials credentials;

  StorageIntegrationProbe(StorageHealth health, IntegrationCredentials credentials) {
    this.health = health;
    this.credentials = credentials;
  }

  @Override
  public String vendor() {
    return VENDOR;
  }

  @Override
  public boolean configured() {
    return credentials.enabled(VENDOR) && health.configured();
  }

  @Override
  public ProbeResult probe() {
    if (!credentials.enabled(VENDOR)) {
      return ProbeResult.notConfigured();
    }
    return switch (health.check()) {
      case OK -> ProbeResult.passed();
      case NOT_CONFIGURED -> ProbeResult.notConfigured();
      case REJECTED -> ProbeResult.rejected();
      case UNREACHABLE -> ProbeResult.unreachable();
    };
  }
}
