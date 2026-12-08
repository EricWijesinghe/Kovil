package com.kovil.system.live;

import com.kovil.shared.error.ProblemException;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;

/**
 * Who is listening. CUSTOMER is anonymous; CONSOLE needs setting:read. The key sets are the only
 * settings and flags a client of that audience may ever see.
 */
public enum LiveAudience {
  CUSTOMER(
      Set.of(
          "integrations.toss.client_key",
          "integrations.toss.mode",
          "home.heroMessage",
          "signup.enabled",
          "payments.enabled",
          "shipping.feeKrw",
          "shipping.freeOverKrw",
          "store.name",
          "brand.primary_color",
          "brand.action_color",
          "shipping.free_threshold_krw"),
      Set.of()),
  CONSOLE(
      Set.of(
          "home.heroMessage",
          "signup.enabled",
          "payments.enabled",
          "shipping.feeKrw",
          "shipping.freeOverKrw",
          "notify.quiet_start",
          "notify.quiet_end",
          "refund.staffLimitKrw",
          "store.name",
          "brand.primary_color",
          "brand.action_color",
          "shipping.free_threshold_krw"),
      Set.of());

  private final Set<String> settingKeys;
  private final Set<String> flagKeys;

  LiveAudience(Set<String> settingKeys, Set<String> flagKeys) {
    this.settingKeys = settingKeys;
    this.flagKeys = flagKeys;
  }

  public Set<String> settingKeys() {
    return settingKeys;
  }

  public Set<String> flagKeys() {
    return flagKeys;
  }

  public boolean allows(String key) {
    return settingKeys.contains(key) || flagKeys.contains(key);
  }

  public boolean requiresAuth() {
    return this == CONSOLE;
  }

  /** Parses the query value, anything unknown is a 400. */
  public static LiveAudience parse(String raw) {
    try {
      return valueOf(raw.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "unknown audience");
    }
  }
}
