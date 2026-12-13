package com.kovil.system.registry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class BrandContrastTest {

  @Test
  void companyBrandDefaultsPassAa() {
    // Black primary, KOVIL pink action (company logo and colour guide).
    assertThatCode(() -> BrandContrast.check("#111111", "#FF3E8A")).doesNotThrowAnyException();
  }

  @Test
  void registryDefaultsAreTheCompanyBrand() {
    assertThat(SettingCatalog.ALL)
        .filteredOn(d -> d.key().startsWith("brand.") && d.key().endsWith("_color"))
        .extracting(d -> d.key() + "=" + d.defaultValue().asString())
        .containsExactlyInAnyOrder("brand.primary_color=#111111", "brand.action_color=#FF3E8A");
  }

  @Test
  void previousDefaultPrimaryIsRejected() {
    assertThatThrownBy(() -> BrandContrast.check("#8B70FF", "#FFB547"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("brand.primary_color on white");
  }

  @Test
  void dullActionColourFailsInkPair() {
    assertThatThrownBy(() -> BrandContrast.check("#111111", "#1D1D1E"))
        .hasMessageContaining("ink on brand.action_color");
  }

  @Test
  void malformedColourIsRejected() {
    assertThatThrownBy(() -> BrandContrast.check("blue", "#FFFFFF"))
        .hasMessageContaining("#RRGGBB");
  }
}
