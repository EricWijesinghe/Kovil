package com.kovil.system.api;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.system.FeeRefusalAudit;
import com.kovil.system.SettingsService;
import com.kovil.system.registry.SettingCatalog;
import org.springframework.security.core.Authentication;

/** Fee-managed keys: 403 without the fee authority, then a fresh step-up. Both before any write. */
final class FeeKeyGate {

  private final SettingsService service;
  private final FeeRefusalAudit refusals;

  FeeKeyGate(SettingsService service, FeeRefusalAudit refusals) {
    this.service = service;
    this.refusals = refusals;
  }

  void check(Authentication authentication, String key, String stepUpToken) {
    String needed = SettingCatalog.FEE_MANAGED.get(key);
    if (needed == null) {
      return;
    }
    boolean held =
        authentication.getAuthorities().stream().anyMatch(a -> needed.equals(a.getAuthority()));
    if (!held) {
      refusals.recordGenericRefusal(Actor.from(authentication), key);
      throw ProblemException.forbidden(key + ": requires " + needed);
    }
    service.requireFeeStepUp(Actor.from(authentication), key, stepUpToken);
  }
}
