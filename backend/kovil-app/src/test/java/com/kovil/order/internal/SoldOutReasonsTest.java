package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class SoldOutReasonsTest {

  @Test
  void acceptsTheFourPickerReasons() {
    assertThat(SoldOutReasons.require("OUT_OF_STOCK")).isEqualTo("OUT_OF_STOCK");
    assertThat(SoldOutReasons.require("RESTOCK_DELAY")).isEqualTo("RESTOCK_DELAY");
    assertThat(SoldOutReasons.require("DEFECT_FOUND")).isEqualTo("DEFECT_FOUND");
    assertThat(SoldOutReasons.require("OTHER")).isEqualTo("OTHER");
  }

  @Test
  void rejectsMissingOrUnknownReason() {
    assertThatThrownBy(() -> SoldOutReasons.require(null)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> SoldOutReasons.require("BORED")).isInstanceOf(ApiException.class);
  }
}
