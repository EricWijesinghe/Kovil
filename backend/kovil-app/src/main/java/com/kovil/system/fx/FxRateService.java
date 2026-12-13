package com.kovil.system.fx;

import com.kovil.system.SettingsService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

/** Customer-facing display rates. Empty when fx.enabled is off. Never on the checkout path. */
@Service
public class FxRateService {

  static final String ENABLED = "fx.enabled";
  static final String MAX_AGE_HOURS = "fx.max_age_hours";
  static final String FALLBACK = "fx.fallback_rates";

  private final SettingsService settings;
  private final FxRateRepository repo;

  FxRateService(SettingsService settings, FxRateRepository repo) {
    this.settings = settings;
    this.repo = repo;
  }

  /** Currency to KRW per unit, with the source of each rate. */
  public Map<String, FxQuote> current(Instant now) {
    if (!settings.resolveBool(ENABLED)) {
      return Map.of();
    }
    long maxAge = settings.resolveLong(MAX_AGE_HOURS);
    return FxQuoteResolver.resolve(
        repo.feedRows(), fallbackRates(settings.resolve(FALLBACK).value()), now, maxAge);
  }

  /** Admin-entered JSON object, e.g. {"USD":"1390.5"}. Anything unreadable is skipped. */
  static Map<String, BigDecimal> fallbackRates(JsonNode value) {
    Map<String, BigDecimal> out = new LinkedHashMap<>();
    if (value == null || !value.isObject()) {
      return out;
    }
    for (Map.Entry<String, JsonNode> e : value.properties()) {
      JsonNode v = e.getValue();
      if (v.isNumber() || v.isString()) {
        try {
          out.put(e.getKey(), new BigDecimal(v.asString()));
        } catch (NumberFormatException ex) {
          // skipped: a bad admin entry must not break the whole table
        }
      }
    }
    return out;
  }
}
