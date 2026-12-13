package com.kovil.integration.solapi.internal;

import com.kovil.integration.solapi.api.SolapiAlimtalkStatus;
import org.springframework.stereotype.Component;

@Component
class SolapiAlimtalkStatusAdapter implements SolapiAlimtalkStatus {

  private final SolapiSettings settings;

  SolapiAlimtalkStatusAdapter(SolapiSettings settings) {
    this.settings = settings;
  }

  @Override
  public boolean configured() {
    return settings.configured() && settings.pfId().isPresent();
  }
}
