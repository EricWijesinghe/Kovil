package com.kovil.integration.juso.internal;

import com.kovil.system.api.IntegrationProbe;
import org.springframework.stereotype.Component;

/** Test connection for juso.go.kr: one sample address lookup with the configured confirm key. */
@Component
class JusoProbe implements IntegrationProbe {

  static final String SAMPLE_KEYWORD = "세종대로 110";

  private final JusoHttpAdapter adapter;

  JusoProbe(JusoHttpAdapter adapter) {
    this.adapter = adapter;
  }

  @Override
  public String vendor() {
    return "juso";
  }

  @Override
  public boolean configured() {
    return adapter.confmKey().isPresent();
  }

  @Override
  public ProbeResult probe() {
    if (!configured()) {
      return ProbeResult.notConfigured();
    }
    return adapter.ping(SAMPLE_KEYWORD) ? ProbeResult.passed() : ProbeResult.rejected();
  }
}
