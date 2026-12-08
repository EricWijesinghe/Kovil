package com.kovil.system.registry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.system.registry.ResolvedSetting.Source;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import tools.jackson.databind.JsonNode;

class SettingRegistryTest {

  private static final String MAX_AGE = "fx.max_age_hours";
  private static final String QUIET = "notify.quiet_start";

  private static SettingRegistry registry(MockEnvironment env) {
    return new SettingRegistry(SettingCatalog.ALL, env);
  }

  @Test
  void validStoredValueWinsAsDb() {
    ResolvedSetting r = registry(new MockEnvironment()).resolve(MAX_AGE, SettingJson.of(48));
    assertThat(r.source()).isEqualTo(Source.DB);
    assertThat(r.value().asInt()).isEqualTo(48);
  }

  @Test
  void invalidStoredValueFallsBackToDefault() {
    ResolvedSetting r = registry(new MockEnvironment()).resolve(MAX_AGE, SettingJson.of("abc"));
    assertThat(r.source()).isEqualTo(Source.DEFAULT);
    assertThat(r.value().asInt()).isEqualTo(96);
  }

  @Test
  void invalidStoredValueFallsBackToEnvSeedBeforeDefault() {
    MockEnvironment env = new MockEnvironment().withProperty("kovil.settings." + MAX_AGE, "24");
    ResolvedSetting r = registry(env).resolve(MAX_AGE, SettingJson.of(9999));
    assertThat(r.source()).isEqualTo(Source.ENV);
    assertThat(r.value().asInt()).isEqualTo(24);
  }

  @Test
  void resetOrMissingStoredValueUsesEnvThenDefault() {
    SettingRegistry plain = registry(new MockEnvironment());
    assertThat(plain.resolve(MAX_AGE, SettingJson.NULL).source()).isEqualTo(Source.DEFAULT);
    assertThat(plain.resolve(MAX_AGE, null).value().asInt()).isEqualTo(96);

    MockEnvironment env = new MockEnvironment().withProperty("kovil.settings." + MAX_AGE, "24");
    assertThat(registry(env).resolve(MAX_AGE, SettingJson.NULL).source()).isEqualTo(Source.ENV);
  }

  @Test
  void invalidEnvSeedFallsBackToDefault() {
    MockEnvironment env = new MockEnvironment().withProperty("kovil.settings." + MAX_AGE, "0");
    ResolvedSetting r = registry(env).resolve(MAX_AGE, null);
    assertThat(r.source()).isEqualTo(Source.DEFAULT);
  }

  @Test
  void textEnvSeedIsReadAsRawString() {
    MockEnvironment env = new MockEnvironment().withProperty("kovil.settings." + QUIET, "22:30");
    JsonNode value = registry(env).resolve(QUIET, null).value();
    assertThat(value.asString()).isEqualTo("22:30");
  }

  @Test
  void unknownKeyIsRejected() {
    assertThatThrownBy(() -> registry(new MockEnvironment()).resolve("no.such.key", null))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
