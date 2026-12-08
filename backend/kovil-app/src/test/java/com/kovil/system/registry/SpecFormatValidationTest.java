package com.kovil.system.registry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;

class SpecFormatValidationTest {

  private static final Map<String, SettingSpec> BY_KEY =
      SettingCatalog.ALL.stream().collect(Collectors.toMap(SettingSpec::key, Function.identity()));

  private static boolean isValid(String key, JsonNode value) {
    try {
      SettingValidator.validate(BY_KEY.get(key), value);
      return true;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"1.0.0", "10.2.33"})
  void semverAcceptsDottedTriples(String value) {
    assertThat(isValid("app.min_version.customer_ios", SettingJson.of(value))).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"1.0", "v1.0.0", "1.0.0-beta"})
  void semverRejectsOtherShapes(String value) {
    assertThat(isValid("app.min_version.customer_ios", SettingJson.of(value))).isFalse();
  }

  @ParameterizedTest
  @CsvSource({"#8B70FF,true", "8B70FF,false", "#8B70F,false"})
  void brandColourIsHexOnly(String value, boolean ok) {
    assertThat(isValid("brand.primary_color", SettingJson.of(value))).isEqualTo(ok);
  }

  @Test
  void cidrAllowlistChecksEveryItem() {
    String key = "security.ip_allowlist_console";
    assertThat(isValid(key, SettingJson.parse("[\"203.0.113.0/24\",\"10.0.0.1/32\"]"))).isTrue();
    assertThat(isValid(key, SettingJson.parse("[\"203.0.113.0/24\",\"not-a-cidr\"]"))).isFalse();
  }

  @Test
  void localeListRejectsBadCodes() {
    assertThat(isValid("i18n.enabled_locales", SettingJson.parse("[\"ko\",\"en-US\"]"))).isTrue();
    assertThat(isValid("i18n.enabled_locales", SettingJson.parse("[\"KOREAN\"]"))).isFalse();
  }

  @Test
  void secretRefsAreNeverWritable() {
    assertThatThrownBy(
            () ->
                SettingValidator.validate(
                    BY_KEY.get("integrations.toss.webhook_secret"), SettingJson.of("x")))
        .hasMessageContaining("secret refs");
  }

  @Test
  void parameterisedFamiliesAreRegistered() {
    assertThat(BY_KEY)
        .containsKeys(
            "notify.template.order_placed.ko",
            "notify.template.marketing_notice.en",
            "fraud.rule.velocity_high.enabled",
            "fraud.rule.velocity_high.threshold",
            "ai.features.search.enabled",
            "ai.features.search.budget_krw",
            "ai.features.search.model");
    assertThat(BY_KEY.get("ai.features.search.enabled").requires()).isEqualTo("ai.enabled");
    assertThat(BY_KEY.get("fraud.rule.geo_mismatch.threshold")).isNull();
  }
}
