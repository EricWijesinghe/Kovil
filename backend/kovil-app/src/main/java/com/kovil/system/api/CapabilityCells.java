package com.kovil.system.api;

import com.kovil.rbac.Capability;
import com.kovil.rbac.CapabilityRow;
import com.kovil.rbac.DangerDirection;
import com.kovil.shared.security.Role;
import com.kovil.system.registry.SettingSpec;
import java.util.Set;

/** Capability cell for one registry key. Not a controller: the write rules live here. */
final class CapabilityCells {

  private CapabilityCells() {}

  /** Critical keys are DEVELOPER-only to write; everything else is ADMIN and up. */
  static Capability cellFor(SettingSpec spec, Set<Role> roles) {
    CapabilityRow row =
        new CapabilityRow(
            spec.key(),
            Role.ADMIN,
            spec.critical() ? Role.DEVELOPER : Role.ADMIN,
            spec.critical(),
            DangerDirection.valueOf(spec.dangerDirection().name()));
    Capability cell = row.capabilityFor(roles);
    boolean writable = cell.write() && !spec.readOnly();
    return new Capability(
        cell.read(), writable, cell.stepUp() && writable, cell.changeRequest() && writable);
  }
}
