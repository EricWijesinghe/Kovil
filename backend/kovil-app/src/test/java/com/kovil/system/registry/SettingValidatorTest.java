package com.kovil.system.registry;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;

class SettingValidatorTest {

  private static final SettingRegistry REGISTRY =
      new SettingRegistry(SettingCatalog.ALL, new org.springframework.mock.env.MockEnvironment());

  private static SettingSpec spec(String key) {
    return REGISTRY.spec(key).orElseThrow();
  }

  @Test
  void intBoundsAreInclusive() {
    SettingSpec s = spec("otp.maxPerHour"); // 1..1000
    assertThatCode(() -> SettingValidator.validate(s, SettingJson.of(1)))
        .doesNotThrowAnyException();
    assertThatCode(() -> SettingValidator.validate(s, SettingJson.of(1000)))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> SettingValidator.validate(s, SettingJson.of(0)))
        .hasMessageContaining("below minimum");
    assertThatThrownBy(() -> SettingValidator.validate(s, SettingJson.of(1001)))
        .hasMessageContaining("above maximum");
  }

  @Test
  void intRejectsFractionsAndStrings() {
    SettingSpec s = spec("otp.maxPerHour");
    assertThatThrownBy(() -> SettingValidator.validate(s, SettingJson.of(2.5)))
        .hasMessageContaining("integer expected");
    assertThatThrownBy(() -> SettingValidator.validate(s, SettingJson.of("5")))
        .hasMessageContaining("integer expected");
  }

  @Test
  void boolRejectsNonBoolean() {
    SettingSpec s = spec("payments.enabled");
    assertThatCode(() -> SettingValidator.validate(s, SettingJson.of(false)))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> SettingValidator.validate(s, SettingJson.of(1)))
        .hasMessageContaining("boolean expected");
  }

  @ParameterizedTest
  @ValueSource(strings = {"disabled", "frankfurter"})
  void enumAcceptsListedChoices(String choice) {
    SettingSpec s = spec("fx.source");
    assertThatCode(() -> SettingValidator.validate(s, SettingJson.of(choice)))
        .doesNotThrowAnyException();
  }

  @Test
  void enumRejectsUnlistedChoice() {
    SettingSpec s = spec("fx.source");
    assertThatThrownBy(() -> SettingValidator.validate(s, SettingJson.of("bank")))
        .hasMessageContaining("one of");
  }

  @Test
  void textRespectsMaxChars() {
    SettingSpec s = spec("notify.quiet_start"); // max 5 chars
    assertThatCode(() -> SettingValidator.validate(s, SettingJson.of("21:00")))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> SettingValidator.validate(s, SettingJson.of("21:000")))
        .hasMessageContaining("longer than");
  }

  @Test
  void jsonAcceptsAnyNonNullShape() {
    SettingSpec s = spec("otp.allowedCountryCodes");
    JsonNode value = SettingJson.parse("[82, 1]");
    assertThatCode(() -> SettingValidator.validate(s, value)).doesNotThrowAnyException();
  }

  @Test
  void nullIsNotAValueForValidation() {
    assertThatThrownBy(() -> SettingValidator.validate(spec("payments.enabled"), SettingJson.NULL))
        .hasMessageContaining("value required");
  }
}
