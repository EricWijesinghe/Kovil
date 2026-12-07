package com.kovil.system.ops;

import com.kovil.shared.security.Role;
import com.kovil.system.ops.VersionGate.Verdict;
import java.util.Collections;
import java.util.Set;

/** Pure per-request decision: maintenance, read-only, then hard version floor. */
public final class MaintenancePolicy {

  /** Which block applies to a request. NONE means pass through. */
  public enum Block {
    NONE,
    MAINTENANCE,
    READ_ONLY,
    UPDATE_REQUIRED
  }

  private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");

  private MaintenancePolicy() {}

  /**
   * Anonymous callers pass an empty role set. clientVersion is "" when the platform header is
   * present but the version header is missing; that counts as below the floor.
   */
  public static Block decide(
      OpsSettings settings, Set<Role> roles, String method, String platform, String clientVersion) {
    if (settings.maintenanceOn() && Collections.disjoint(roles, settings.allowRoles())) {
      return Block.MAINTENANCE;
    }
    if (settings.readOnly() && !READ_METHODS.contains(method) && !roles.contains(Role.DEVELOPER)) {
      return Block.READ_ONLY;
    }
    if (platform != null && OpsKeys.PLATFORMS.contains(platform)) {
      Verdict verdict =
          VersionGate.verdict(
              clientVersion, settings.minVersions().get(platform), settings.hardUpdate());
      if (verdict == Verdict.HARD_UPDATE) {
        return Block.UPDATE_REQUIRED;
      }
    }
    return Block.NONE;
  }
}
