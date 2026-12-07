package com.kovil.system.registry;

import com.kovil.shared.security.Role;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * Typed, server-owned description of one setting (control center spec 1.1). Every field except
 * bounds, choices, requires and order is mandatory; the compact constructor enforces that.
 */
public record SettingSpec(
    String key,
    String group,
    Type type,
    BigDecimal min,
    BigDecimal max,
    Integer maxChars,
    List<String> choices,
    JsonNode defaultValue,
    Scope scope,
    Set<Role> editors,
    boolean critical,
    DangerDirection dangerDirection,
    boolean tightenOnly,
    Applies applies,
    boolean readOnly,
    String requires,
    OrderRule order,
    String pattern,
    Widget widget) {

  /** Value shape. SECRET_REF is presence-only and never stored in setting values. */
  public enum Type {
    INT,
    DECIMAL,
    BOOL,
    TEXT,
    ENUM,
    JSON,
    MONEY_KRW,
    PERCENT,
    DURATION,
    SECRET_REF,
    SEMVER
  }

  /** Custom editor for a field. Anything without one renders with the default control. */
  public enum Widget {
    COLOR,
    CIDR_LIST,
    TEMPLATE
  }

  public enum Scope {
    GLOBAL,
    ENV_SEED,
    ROLE,
    SELLER,
    LOCALE,
    CATEGORY
  }

  /** Which direction of movement is the risky one. NONE: no confirm dialog. */
  public enum DangerDirection {
    UP,
    DOWN,
    NONE
  }

  /** When a saved value takes effect for readers. */
  public enum Applies {
    INSTANT,
    CACHE_TTL,
    REBUILD,
    RESTART
  }

  public SettingSpec {
    requireText(key, "key");
    requireText(group, "group");
    requireNonNull(type, key, "type");
    requireNonNull(defaultValue, key, "default");
    requireNonNull(scope, key, "scope");
    requireNonNull(dangerDirection, key, "dangerDirection");
    requireNonNull(applies, key, "applies");
    if (editors == null || editors.isEmpty()) {
      throw new IllegalArgumentException(key + ": editors required");
    }
    if (type == Type.ENUM && (choices == null || choices.isEmpty())) {
      throw new IllegalArgumentException(key + ": ENUM needs choices");
    }
    if (min != null && max != null && min.compareTo(max) > 0) {
      throw new IllegalArgumentException(key + ": min > max");
    }
    if (pattern != null) {
      java.util.regex.Pattern.compile(pattern);
    }
    choices = choices == null ? null : List.copyOf(choices);
    editors = Set.copyOf(editors);
  }

  private static void requireText(String value, String field) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(field + " required");
    }
  }

  private static void requireNonNull(Object value, String key, String field) {
    if (value == null) {
      throw new IllegalArgumentException(key + ": " + field + " required");
    }
  }
}
