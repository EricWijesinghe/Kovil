package com.kovil.system;

import com.kovil.system.registry.BrandContrast;
import com.kovil.system.registry.OrderRule;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.system.registry.SettingSpec;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Cross-field rules (order, requires) checked on the post-save effective state. */
@Component
class SettingRules {

  private static final String BRAND_PRIMARY = "brand.primary_color";
  private static final String BRAND_ACTION = "brand.action_color";

  private final SettingRegistry registry;
  private final SettingChangePlanner planner;

  SettingRules(SettingRegistry registry, SettingChangePlanner planner) {
    this.registry = registry;
    this.planner = planner;
  }

  /** Changed keys, the specs they affect (both directions), and those specs' partners. */
  Set<String> lockSet(Collection<String> changed) {
    Set<String> out = new TreeSet<>(changed);
    for (SettingSpec spec : registry.all()) {
      if (touches(spec, changed)) {
        out.add(spec.key());
        if (spec.order() != null) {
          out.add(spec.order().other());
        }
        if (spec.requires() != null) {
          out.add(spec.requires());
        }
      }
    }
    return out;
  }

  /** Throws IllegalArgumentException when any affected rule fails after the save. */
  void check(Collection<SettingChange> diff, Map<String, Setting> locked) {
    Map<String, JsonNode> planned = new HashMap<>();
    diff.forEach(c -> planned.put(c.key(), c.newStored()));
    Set<String> changed = planned.keySet();
    for (SettingSpec spec : registry.all()) {
      if (touches(spec, changed)) {
        checkOne(spec, planned, locked);
      }
    }
    if (changed.contains(BRAND_PRIMARY) || changed.contains(BRAND_ACTION)) {
      BrandContrast.check(
          planner.effective(BRAND_PRIMARY, planned, locked).value().asString(),
          planner.effective(BRAND_ACTION, planned, locked).value().asString());
    }
  }

  private void checkOne(
      SettingSpec spec, Map<String, JsonNode> planned, Map<String, Setting> locked) {
    JsonNode self = planner.effective(spec.key(), planned, locked).value();
    if (spec.requires() != null
        && !self.equals(spec.defaultValue())
        && !isOn(planner.effective(spec.requires(), planned, locked).value())) {
      throw new IllegalArgumentException(spec.key() + ": requires " + spec.requires() + " on");
    }
    if (spec.order() != null) {
      checkOrder(spec, self, planner.effective(spec.order().other(), planned, locked).value());
    }
  }

  private static void checkOrder(SettingSpec spec, JsonNode self, JsonNode other) {
    OrderRule rule = spec.order();
    if (!self.isNumber() || !other.isNumber()) {
      return;
    }
    if (!rule.holds(self.decimalValue(), other.decimalValue())) {
      throw new IllegalArgumentException(
          spec.key() + ": must be " + rule.relation() + " " + rule.other());
    }
  }

  private static boolean isOn(JsonNode node) {
    return node.isBoolean() && node.booleanValue();
  }

  private static boolean touches(SettingSpec spec, Collection<String> changed) {
    return changed.contains(spec.key())
        || (spec.order() != null && changed.contains(spec.order().other()))
        || (spec.requires() != null && changed.contains(spec.requires()));
  }
}
