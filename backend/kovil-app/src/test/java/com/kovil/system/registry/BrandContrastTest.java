package com.kovil.system.registry;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class BrandContrastTest {

  @Test
  void shippedLightPrimaryPassesAaOnWhite() {
    assertThatCode(() -> BrandContrast.check("#5B3FD6", "#FFB547")).doesNotThrowAnyException();
  }

  @Test
  void previousDefaultPrimaryIsRejected() {
    assertThatThrownBy(() -> BrandContrast.check("#8B70FF", "#FFB547"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("brand.primary_color on white");
  }

  @Test
  void dullActionColourFailsInkPair() {
    assertThatThrownBy(() -> BrandContrast.check("#5B3FD6", "#1D1D1E"))
        .hasMessageContaining("ink on brand.action_color");
  }

  @Test
  void malformedColourIsRejected() {
    assertThatThrownBy(() -> BrandContrast.check("blue", "#FFFFFF"))
        .hasMessageContaining("#RRGGBB");
  }
}
