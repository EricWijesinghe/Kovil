package com.kovil.system.api;

import com.kovil.rbac.Capability;
import com.kovil.rbac.CapabilityMatrix;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.system.dashboard.DashboardWidget;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.system.registry.SettingSpec;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Per-key capability cells for the caller (control center spec 1.4 item 5). Every registry key is
 * derived from its spec: read for ADMIN and up, write for its editor role, read-only keys never
 * writable. Matrix rows that are not registry keys stay as they were. Dashboard widgets appear as
 * read-only keys (dashboard.widget.*).
 */
@RestController
@RequestMapping("/v1/me/capabilities")
public class CapabilityController {

  private final SettingRegistry registry;

  CapabilityController(SettingRegistry registry) {
    this.registry = registry;
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public Map<String, Map<String, Boolean>> mine(Authentication authentication) {
    Set<Role> roles = Actor.from(authentication).roles();
    Map<String, Map<String, Boolean>> out = new LinkedHashMap<>();
    CapabilityMatrix.forRoles(roles).forEach((key, cell) -> out.put(key, cell.toMap()));
    for (SettingSpec spec : registry.all()) {
      out.put(spec.key(), CapabilityCells.cellFor(spec, roles).toMap());
    }
    for (DashboardWidget widget : DashboardWidget.values()) {
      out.put(
          widget.capabilityKey(),
          new Capability(widget.visibleTo(roles), false, false, false).toMap());
    }
    return out;
  }
}
