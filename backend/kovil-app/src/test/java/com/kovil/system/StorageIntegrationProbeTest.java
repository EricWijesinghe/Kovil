package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.media.api.StorageHealth;
import com.kovil.system.api.IntegrationProbe.ProbeResult;
import org.junit.jupiter.api.Test;

class StorageIntegrationProbeTest {

  private final StorageHealth health = mock(StorageHealth.class);

  @Test
  void mapsTheMediaHealthCheck() {
    when(health.configured()).thenReturn(true);
    when(health.check()).thenReturn(StorageHealth.Result.REJECTED);
    StorageIntegrationProbe probe =
        new StorageIntegrationProbe(health, new FakeIntegrationCredentials());

    assertThat(probe.configured()).isTrue();
    assertThat(probe.probe()).isEqualTo(ProbeResult.rejected());
  }

  @Test
  void disabledVendorIsDormant() {
    when(health.configured()).thenReturn(true);
    StorageIntegrationProbe probe =
        new StorageIntegrationProbe(health, new FakeIntegrationCredentials().disable("storage"));

    assertThat(probe.configured()).isFalse();
    assertThat(probe.probe()).isEqualTo(ProbeResult.notConfigured());
  }
}
