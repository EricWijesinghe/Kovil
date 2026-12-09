package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.integration.carrier.api.CarrierCode;
import org.junit.jupiter.api.Test;

class CarrierNamesTest {

  @Test
  void everyCarrierHasAnEnglishName() {
    for (CarrierCode code : CarrierCode.values()) {
      assertThat(CarrierNames.englishName(code.name())).as(code.name()).isNotEqualTo(code.name());
    }
  }

  @Test
  void unknownCodeIsShownRaw() {
    assertThat(CarrierNames.englishName("NOPE")).isEqualTo("NOPE");
  }
}
