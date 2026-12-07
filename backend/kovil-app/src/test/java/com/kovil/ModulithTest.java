package com.kovil;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModulithTest {

  @Test
  void moduleBoundariesHold() {
    ApplicationModules.of(KovilApplication.class).verify();
  }
}
