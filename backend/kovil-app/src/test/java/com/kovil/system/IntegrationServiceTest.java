package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.system.IntegrationStatusRepository.LastTest;
import com.kovil.system.registry.SettingCatalog;
import com.kovil.system.registry.SettingSpec;
import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class IntegrationServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

  @Test
  void dormantWhenUnconfiguredWhateverTheLastTestSaid() {
    assertThat(IntegrationService.status(false, null)).isEqualTo("DORMANT");
    assertThat(IntegrationService.status(false, new LastTest(true, "ok", NOW)))
        .isEqualTo("DORMANT");
  }

  @Test
  void errorOnlyWhenTheLastTestFailed() {
    assertThat(IntegrationService.status(true, null)).isEqualTo("ACTIVE");
    assertThat(IntegrationService.status(true, new LastTest(true, "ok", NOW))).isEqualTo("ACTIVE");
    assertThat(IntegrationService.status(true, new LastTest(false, "rejected", NOW)))
        .isEqualTo("ERROR");
  }

  @Test
  void everyVendorHasItsToggleAndRequiredFieldsInTheRegistry() {
    Map<String, SettingSpec> byKey =
        SettingCatalog.ALL.stream().collect(Collectors.toMap(SettingSpec::key, s -> s));

    for (IntegrationVendor vendor : IntegrationVendor.values()) {
      SettingSpec toggle = byKey.get(vendor.key("enabled"));
      assertThat(toggle).as(vendor.key("enabled")).isNotNull();
      assertThat(toggle.type()).isEqualTo(SettingSpec.Type.BOOL);
      assertThat(toggle.critical()).isTrue();
      for (String field : vendor.requiredFields()) {
        assertThat(byKey).containsKey(vendor.key(field));
      }
    }
  }

  @Test
  void integrationRowsAreCriticalAndDeveloperOnly() {
    SettingCatalog.ALL.stream()
        .filter(s -> s.key().startsWith("integrations."))
        .forEach(
            s -> {
              assertThat(s.critical()).as(s.key()).isTrue();
              assertThat(s.editors())
                  .as(s.key())
                  .containsExactly(com.kovil.shared.security.Role.DEVELOPER);
            });
  }

  @Test
  void vendorLookupIsByIdOnly() {
    assertThat(IntegrationVendor.of("toss")).contains(IntegrationVendor.TOSS);
    assertThat(IntegrationVendor.of("TOSS")).isEmpty();
  }
}
