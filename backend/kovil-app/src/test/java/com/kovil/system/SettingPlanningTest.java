package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.security.Role;
import com.kovil.system.registry.OrderRule;
import com.kovil.system.registry.SettingCatalog;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.system.registry.SettingSpec;
import com.kovil.system.registry.SettingSpec.Applies;
import com.kovil.system.registry.SettingSpec.DangerDirection;
import com.kovil.system.registry.SettingSpec.Scope;
import com.kovil.system.registry.SettingSpec.Type;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import tools.jackson.databind.JsonNode;

class SettingPlanningTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

  private final SettingRegistry registry =
      new SettingRegistry(SettingCatalog.ALL, new MockEnvironment());
  private final SettingChangePlanner planner = new SettingChangePlanner(registry);

  private static Setting row(String key, JsonNode value) {
    return new Setting(key, value, false, NOW, null);
  }

  @Test
  void criticalKeyIsFlaggedForChangeRequest() {
    Map<String, Setting> locked =
        Map.of("payments.enabled", row("payments.enabled", SettingJson.of(true)));
    List<SettingChange> diff =
        planner.plan(Map.of("payments.enabled", SettingJson.of(false)), locked);
    assertThat(diff).hasSize(1);
    assertThat(diff.getFirst().critical()).isTrue();
    assertThat(diff.getFirst().dangerous()).isTrue();
  }

  @Test
  void unchangedValueIsDropped() {
    Map<String, Setting> locked = Map.of("fx.enabled", row("fx.enabled", SettingJson.of(true)));
    assertThat(planner.plan(Map.of("fx.enabled", SettingJson.of(true)), locked)).isEmpty();
  }

  @Test
  void resetStoresJsonNullAndEffectiveFallsBackToDefault() {
    Map<String, Setting> locked =
        Map.of("otp.maxPerHour", row("otp.maxPerHour", SettingJson.of(9)));
    SettingChange change =
        planner.plan(Map.of("otp.maxPerHour", SettingJson.NULL), locked).getFirst();
    assertThat(change.newStored().isNull()).isTrue();
    assertThat(change.newEffective().asInt()).isEqualTo(5);
    assertThat(change.critical()).isTrue();
  }

  @Test
  void invalidEntryFailsPlanning() {
    Map<String, Setting> locked =
        Map.of("otp.maxPerHour", row("otp.maxPerHour", SettingJson.of(5)));
    assertThatThrownBy(() -> planner.plan(Map.of("otp.maxPerHour", SettingJson.of(5000)), locked))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("above maximum");
  }

  @Test
  void tightenOnlyMovingPastDefaultForcesChangeRequest() {
    SettingSpec promo =
        custom("promo.max_pct", Type.INT, SettingJson.of(50), DangerDirection.UP, true, null, null);
    assertThat(CriticalGuard.forcesChangeRequest(promo, SettingJson.of(60))).isTrue();
    assertThat(CriticalGuard.forcesChangeRequest(promo, SettingJson.of(40))).isFalse();
  }

  @Test
  void dangerDirectionRulesByType() {
    SettingSpec up =
        custom("x.up", Type.INT, SettingJson.of(1), DangerDirection.UP, false, null, null);
    SettingSpec down =
        custom("x.down", Type.BOOL, SettingJson.of(true), DangerDirection.DOWN, false, null, null);
    SettingSpec none =
        custom("x.none", Type.INT, SettingJson.of(1), DangerDirection.NONE, false, null, null);
    assertThat(CriticalGuard.movesDangerously(up, SettingJson.of(1), SettingJson.of(2))).isTrue();
    assertThat(CriticalGuard.movesDangerously(up, SettingJson.of(2), SettingJson.of(1))).isFalse();
    assertThat(CriticalGuard.movesDangerously(down, SettingJson.of(true), SettingJson.of(false)))
        .isTrue();
    assertThat(CriticalGuard.movesDangerously(down, SettingJson.of(false), SettingJson.of(true)))
        .isFalse();
    assertThat(CriticalGuard.movesDangerously(none, SettingJson.of(1), SettingJson.of(9)))
        .isFalse();
  }

  @Test
  void orderRuleIsCheckedOnPostSaveState() {
    SettingSpec cap =
        custom("shop.cap", Type.INT, SettingJson.of(100), DangerDirection.NONE, false, null, null);
    SettingSpec floor =
        custom(
            "shop.floor",
            Type.INT,
            SettingJson.of(10),
            DangerDirection.NONE,
            false,
            null,
            new OrderRule("shop.cap", OrderRule.Relation.LT));
    SettingRegistry reg = new SettingRegistry(List.of(cap, floor), new MockEnvironment());
    SettingChangePlanner plan = new SettingChangePlanner(reg);
    SettingRules rules = new SettingRules(reg, plan);
    Map<String, Setting> locked =
        Map.of(
            "shop.cap",
            row("shop.cap", SettingJson.of(100)),
            "shop.floor",
            row("shop.floor", SettingJson.of(10)));

    List<SettingChange> lower = plan.plan(Map.of("shop.cap", SettingJson.of(5)), locked);
    assertThatThrownBy(() -> rules.check(lower, locked))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("shop.floor: must be LT shop.cap");

    List<SettingChange> ok = plan.plan(Map.of("shop.cap", SettingJson.of(50)), locked);
    rules.check(ok, locked);
  }

  @Test
  void requiresSwitchMustBeOnForNonDefaultValue() {
    SettingSpec sw =
        custom(
            "shop.enabled",
            Type.BOOL,
            SettingJson.of(false),
            DangerDirection.NONE,
            false,
            null,
            null);
    SettingSpec rate =
        custom(
            "shop.rate",
            Type.INT,
            SettingJson.of(5),
            DangerDirection.NONE,
            false,
            "shop.enabled",
            null);
    SettingRegistry reg = new SettingRegistry(List.of(sw, rate), new MockEnvironment());
    SettingChangePlanner plan = new SettingChangePlanner(reg);
    SettingRules rules = new SettingRules(reg, plan);
    Map<String, Setting> locked =
        Map.of(
            "shop.enabled",
            row("shop.enabled", SettingJson.of(false)),
            "shop.rate",
            row("shop.rate", SettingJson.of(5)));

    List<SettingChange> rateOnly = plan.plan(Map.of("shop.rate", SettingJson.of(7)), locked);
    assertThatThrownBy(() -> rules.check(rateOnly, locked))
        .hasMessageContaining("requires shop.enabled on");

    Map<String, JsonNode> both =
        Map.of("shop.enabled", SettingJson.of(true), "shop.rate", SettingJson.of(7));
    List<SettingChange> withSwitch = plan.plan(both, locked);
    rules.check(withSwitch, locked);
  }

  private static SettingSpec custom(
      String key,
      Type type,
      JsonNode def,
      DangerDirection dir,
      boolean tightenOnly,
      String requires,
      OrderRule order) {
    return new SettingSpec(
        key,
        key.substring(0, key.indexOf('.')),
        type,
        null,
        null,
        null,
        null,
        def,
        Scope.GLOBAL,
        Set.of(Role.ADMIN, Role.DEVELOPER),
        false,
        dir,
        tightenOnly,
        Applies.INSTANT,
        false,
        requires,
        order,
        null,
        null);
  }
}
