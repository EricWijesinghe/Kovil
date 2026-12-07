package com.kovil.system.registry;

import java.math.BigDecimal;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;

/**
 * Type, bounds and choice checks for one value against its spec. Throws IllegalArgumentException.
 */
public final class SettingValidator {

  private static final Pattern SEMVER = Pattern.compile("\\d+\\.\\d+\\.\\d+");

  private SettingValidator() {}

  public static void validate(SettingSpec spec, JsonNode value) {
    if (value == null || value.isNull() || value.isMissingNode()) {
      throw fail(spec, "value required");
    }
    switch (spec.type()) {
      case INT, MONEY_KRW, PERCENT, DURATION -> checkIntegral(spec, value);
      case DECIMAL -> checkNumber(spec, value);
      case BOOL -> requireThat(spec, value.isBoolean(), "boolean expected");
      case TEXT -> checkText(spec, value);
      case ENUM ->
          requireThat(
              spec,
              value.isString() && spec.choices().contains(value.asString()),
              "one of " + spec.choices());
      case SEMVER -> checkMatch(spec, value, SEMVER, "x.y.z expected");
      case JSON -> checkJson(spec, value);
      case SECRET_REF -> throw fail(spec, "secret refs are not writable as settings");
    }
  }

  private static void checkIntegral(SettingSpec spec, JsonNode value) {
    requireThat(spec, value.isIntegralNumber(), "integer expected");
    checkRange(spec, value.decimalValue());
  }

  private static void checkNumber(SettingSpec spec, JsonNode value) {
    requireThat(spec, value.isNumber(), "number expected");
    checkRange(spec, value.decimalValue());
  }

  private static void checkText(SettingSpec spec, JsonNode value) {
    requireThat(spec, value.isString(), "string expected");
    if (spec.maxChars() != null && value.asString().length() > spec.maxChars()) {
      throw fail(spec, "longer than " + spec.maxChars() + " characters");
    }
    if (spec.pattern() != null) {
      checkMatch(spec, value, Pattern.compile(spec.pattern()), "format " + spec.pattern());
    }
  }

  /** JSON values are shape-free except arrays whose string items must match the pattern. */
  private static void checkJson(SettingSpec spec, JsonNode value) {
    if (spec.pattern() == null || !value.isArray()) {
      return;
    }
    Pattern item = Pattern.compile(spec.pattern());
    for (JsonNode element : value) {
      checkMatch(spec, element, item, "items must match " + spec.pattern());
    }
  }

  private static void checkMatch(SettingSpec spec, JsonNode value, Pattern re, String expected) {
    requireThat(spec, value.isString() && re.matcher(value.asString()).matches(), expected);
  }

  private static void checkRange(SettingSpec spec, BigDecimal number) {
    if (spec.min() != null && number.compareTo(spec.min()) < 0) {
      throw fail(spec, "below minimum " + spec.min().toPlainString());
    }
    if (spec.max() != null && number.compareTo(spec.max()) > 0) {
      throw fail(spec, "above maximum " + spec.max().toPlainString());
    }
  }

  private static void requireThat(SettingSpec spec, boolean ok, String expected) {
    if (!ok) {
      throw fail(spec, expected);
    }
  }

  private static IllegalArgumentException fail(SettingSpec spec, String detail) {
    return new IllegalArgumentException(spec.key() + ": " + detail);
  }
}
