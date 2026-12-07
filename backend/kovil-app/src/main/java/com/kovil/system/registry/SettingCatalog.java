package com.kovil.system.registry;

import static com.kovil.system.registry.SettingSpec.DangerDirection.DOWN;
import static com.kovil.system.registry.SettingSpec.DangerDirection.NONE;
import static com.kovil.system.registry.SettingSpec.DangerDirection.UP;

import com.kovil.shared.security.Role;
import com.kovil.system.registry.SettingSpec.Applies;
import com.kovil.system.registry.SettingSpec.DangerDirection;
import com.kovil.system.registry.SettingSpec.Scope;
import com.kovil.system.registry.SettingSpec.Type;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * Compiled setting specs. Group is the key prefix before the first dot. Critical keys are
 * DEVELOPER-only; the rest are editable by ADMIN and DEVELOPER.
 */
public final class SettingCatalog {

  public static final List<SettingSpec> ALL =
      List.of(
          bool("payments.enabled", true, true, DOWN),
          bool("sms.enabled", true, true, DOWN),
          bool("signup.enabled", true, true, DOWN),
          bool("review.autoApprove", false, true, UP),
          integer("otp.maxPerHour", 5, 1, 1000, true, UP),
          json("otp.allowedCountryCodes", "[82]", true, UP),
          integer("otp.globalMaxPerHour", 3000, 1, 100_000, true, UP),
          integer("orders.unpaidTtlMinutes", 30, 5, 1440, true, DOWN),
          integer("orders.maxOpenPerUser", 3, 1, 100, true, UP),
          integer("orders.auto_confirm_days", 7, 0, 90, false, NONE),
          integer("pricing.reference_window_days", 30, 1, 365, false, NONE),
          money("refund.staffLimitKrw", 50_000, 0, 1_000_000, false, UP),
          money("shipping.feeKrw", 3_000, 0, 30_000, false, UP),
          money("shipping.freeOverKrw", 30_000, 0, 1_000_000, false, UP),
          text("notify.quiet_start", "21:00", 5, true, NONE),
          text("notify.quiet_end", "08:00", 5, true, NONE),
          bool("notify.push.enabled", false, true, UP),
          bool("notify.alimtalk.enabled", false, true, UP),
          bool("points.enabled", false, true, UP),
          bool("coupons.enabled", false, true, UP),
          bool("referral.enabled", false, true, UP),
          bool("settlement.enabled", false, true, UP),
          bool("fx.enabled", true, false, DOWN),
          choice("fx.source", "disabled", List.of("disabled", "ecos"), true, NONE),
          integer("fx.spread_bps", 0, 0, 1000, true, NONE),
          integer("fx.max_age_hours", 96, 1, 720, false, UP));

  private SettingCatalog() {}

  private static SettingSpec bool(String key, boolean def, boolean critical, DangerDirection dir) {
    return spec(key, Type.BOOL, SettingJson.of(def), null, null, null, null, critical, dir);
  }

  private static SettingSpec integer(
      String key, long def, long min, long max, boolean critical, DangerDirection dir) {
    return spec(
        key,
        Type.INT,
        SettingJson.of(def),
        BigDecimal.valueOf(min),
        BigDecimal.valueOf(max),
        null,
        null,
        critical,
        dir);
  }

  private static SettingSpec money(
      String key, long def, long min, long max, boolean critical, DangerDirection dir) {
    return spec(
        key,
        Type.MONEY_KRW,
        SettingJson.of(def),
        BigDecimal.valueOf(min),
        BigDecimal.valueOf(max),
        null,
        null,
        critical,
        dir);
  }

  private static SettingSpec text(
      String key, String def, int maxChars, boolean critical, DangerDirection dir) {
    return spec(key, Type.TEXT, SettingJson.of(def), null, null, maxChars, null, critical, dir);
  }

  private static SettingSpec choice(
      String key, String def, List<String> choices, boolean critical, DangerDirection dir) {
    return spec(key, Type.ENUM, SettingJson.of(def), null, null, null, choices, critical, dir);
  }

  private static SettingSpec json(String key, String def, boolean critical, DangerDirection dir) {
    return spec(key, Type.JSON, SettingJson.parse(def), null, null, null, null, critical, dir);
  }

  private static SettingSpec spec(
      String key,
      Type type,
      JsonNode def,
      BigDecimal min,
      BigDecimal max,
      Integer maxChars,
      List<String> choices,
      boolean critical,
      DangerDirection dir) {
    Set<Role> editors = critical ? Set.of(Role.DEVELOPER) : Set.of(Role.ADMIN, Role.DEVELOPER);
    return new SettingSpec(
        key,
        key.substring(0, key.indexOf('.')),
        type,
        min,
        max,
        maxChars,
        choices,
        def,
        Scope.GLOBAL,
        editors,
        critical,
        dir,
        false,
        Applies.INSTANT,
        false,
        null,
        null);
  }
}
