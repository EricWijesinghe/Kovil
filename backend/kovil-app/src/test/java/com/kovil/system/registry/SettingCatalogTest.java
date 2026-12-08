package com.kovil.system.registry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.security.Role;
import com.kovil.system.registry.SettingSpec.Applies;
import com.kovil.system.registry.SettingSpec.DangerDirection;
import com.kovil.system.registry.SettingSpec.Scope;
import com.kovil.system.registry.SettingSpec.Type;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class SettingCatalogTest {

  @Test
  void everyCatalogSpecIsComplete() {
    assertThat(SettingCatalog.ALL).isNotEmpty();
    for (SettingSpec spec : SettingCatalog.ALL) {
      assertThat(spec.key()).matches("[a-z][a-zA-Z0-9_.]*");
      assertThat(spec.group()).isNotBlank();
      assertThat(spec.scope()).isNotNull();
      assertThat(spec.dangerDirection()).isNotNull();
      assertThat(spec.applies()).isNotNull();
      assertThat(spec.editors()).isNotEmpty();
      assertThat(spec.defaultValue().isNull()).as(spec.key()).isFalse();
      if (spec.type() == Type.SECRET_REF) {
        continue;
      }
      assertThatCode(() -> SettingValidator.validate(spec, spec.defaultValue()))
          .as(spec.key())
          .doesNotThrowAnyException();
    }
  }

  @Test
  void criticalSpecsAreDeveloperOnlyAndNumericSpecsHaveBounds() {
    for (SettingSpec spec : SettingCatalog.ALL) {
      if (spec.critical()) {
        assertThat(spec.editors()).as(spec.key()).containsExactly(Role.DEVELOPER);
      }
      if (spec.type() == Type.INT || spec.type() == Type.MONEY_KRW) {
        assertThat(spec.min()).as(spec.key()).isNotNull();
        assertThat(spec.max()).as(spec.key()).isNotNull();
      }
    }
  }

  @Test
  void everyControlCenterCategoryHasSettings() {
    Set<String> groups =
        SettingCatalog.ALL.stream().map(SettingSpec::group).collect(Collectors.toSet());
    assertThat(groups)
        .containsAll(
            List.of(
                "store",
                "catalog",
                "checkout",
                "shipping",
                "returns",
                "promo",
                "ads",
                "notify",
                "i18n",
                "search",
                "ai",
                "trust",
                "fraud",
                "seller",
                "security",
                "ops",
                "app",
                "integrations",
                "data"));
  }

  @Test
  void catalogKeysAreUnique() {
    assertThatCode(() -> new SettingRegistry(SettingCatalog.ALL, new MockEnvironment()))
        .doesNotThrowAnyException();
  }

  @Test
  void duplicateKeyIsRejectedAtStartup() {
    List<SettingSpec> twice = List.of(SettingCatalog.ALL.getFirst(), SettingCatalog.ALL.getFirst());
    assertThatThrownBy(() -> new SettingRegistry(twice, new MockEnvironment()))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void incompleteSpecIsRejected() {
    assertThatThrownBy(
            () ->
                new SettingSpec(
                    "x.flag",
                    "x",
                    Type.BOOL,
                    null,
                    null,
                    null,
                    null,
                    null,
                    Scope.GLOBAL,
                    Set.of(Role.ADMIN),
                    false,
                    DangerDirection.NONE,
                    false,
                    Applies.INSTANT,
                    false,
                    null,
                    null,
                    null,
                    null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("default required");
  }

  @Test
  void enumWithoutChoicesIsRejected() {
    assertThatThrownBy(
            () ->
                new SettingSpec(
                    "x.mode",
                    "x",
                    Type.ENUM,
                    null,
                    null,
                    null,
                    null,
                    SettingJson.of("a"),
                    Scope.GLOBAL,
                    Set.of(Role.ADMIN),
                    false,
                    DangerDirection.NONE,
                    false,
                    Applies.INSTANT,
                    false,
                    null,
                    null,
                    null,
                    null))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
