package com.kovil.catalog.internal;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Checks product attributes against a category schema. Unknown keys, missing required keys and
 * wrong value types are rejected with VALIDATION_FAILED (first breach wins).
 */
final class AttributeValidator {

  private static final Pattern COUNTRY = Pattern.compile("[A-Z]{2}");
  private static final int MAX_TEXT = 500;
  private static final int MAX_LONG_TEXT = 5000;
  private static final int MAX_LIST = 50;

  private AttributeValidator() {}

  static Map<String, Object> validate(List<AttributeSpec> schema, Map<String, Object> attrs) {
    if (attrs == null) {
      throw CatalogErrors.invalid("attributes required");
    }
    Map<String, AttributeSpec> byKey = new HashMap<>();
    schema.forEach(spec -> byKey.put(spec.key(), spec));
    attrs.keySet().forEach(key -> requireKnown(byKey, key));
    for (AttributeSpec spec : schema) {
      if (spec.required() && attrs.get(spec.key()) == null) {
        throw CatalogErrors.invalid("attribute " + spec.key() + " is required");
      }
    }
    attrs.forEach((key, value) -> requireFits(byKey.get(key), value));
    return Map.copyOf(attrs);
  }

  private static void requireKnown(Map<String, AttributeSpec> byKey, String key) {
    if (!byKey.containsKey(key)) {
      throw CatalogErrors.invalid("unknown attribute " + key);
    }
  }

  private static void requireFits(AttributeSpec spec, Object value) {
    if (!fits(spec, value)) {
      throw CatalogErrors.invalid("attribute " + spec.key() + " has an invalid value");
    }
  }

  static boolean fits(AttributeSpec spec, Object value) {
    return switch (spec.valueType()) {
      case "TEXT" -> value instanceof String s && !s.isBlank() && s.length() <= MAX_TEXT;
      case "LONG_TEXT" -> value instanceof String s && !s.isBlank() && s.length() <= MAX_LONG_TEXT;
      case "DATE" -> value instanceof String s && isDate(s);
      case "BOOL" -> value instanceof Boolean;
      case "ENUM" -> value instanceof String s && spec.enumValues().contains(s);
      case "COUNTRY" -> value instanceof String s && COUNTRY.matcher(s).matches();
      case "TEXT_LIST" -> value instanceof List<?> list && isTextList(list);
      default -> false;
    };
  }

  private static boolean isDate(String s) {
    try {
      LocalDate.parse(s);
      return true;
    } catch (DateTimeParseException e) {
      return false;
    }
  }

  private static boolean isTextList(List<?> list) {
    return list.size() <= MAX_LIST
        && list.stream().allMatch(item -> item instanceof String s && !s.isBlank());
  }
}
