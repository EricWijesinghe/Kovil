package com.kovil.rbac;

import com.kovil.shared.security.Role;
import java.util.Set;

/**
 * One matrix row: who may read and edit a key, and what a write costs. {@code editMin} is the
 * lowest role allowed to write; a critical key is always DEVELOPER-only (CriticalGuard rule).
 */
public record CapabilityRow(
    String key, Role readMin, Role editMin, boolean critical, DangerDirection danger) {

  /** Caller holds a role at or above {@code min}. Role ordinal order: DEVELOPER is highest. */
  static boolean atLeast(Set<Role> roles, Role min) {
    return roles.stream().anyMatch(r -> r.ordinal() <= min.ordinal());
  }

  public Capability capabilityFor(Set<Role> roles) {
    boolean read = atLeast(roles, readMin);
    boolean write = atLeast(roles, editMin);
    boolean stepUp = write && (critical || danger != DangerDirection.NONE);
    return new Capability(read, write, stepUp, write && critical);
  }
}
