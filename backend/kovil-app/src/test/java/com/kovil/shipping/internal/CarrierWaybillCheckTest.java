package com.kovil.shipping.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CarrierWaybillCheckTest {

  private final CarrierWaybillCheck check = new CarrierWaybillCheck();

  @Test
  void aliasResolvesToTheStoredEnumName() {
    assertThat(check.carrierCode("cj")).contains("CJ_LOGISTICS");
    assertThat(check.carrierCode("hanjin")).contains("HANJIN");
  }

  @Test
  void unknownCarrierIsEmpty() {
    assertThat(check.carrierCode("CJ_EXPRESS")).isEmpty();
  }
}
