package com.kovil.rbac;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Named permission sets for STAFF accounts. Stored per account (table staff_permission_preset), so
 * no Role value is added: a STAFF account with a preset holds exactly the preset's permissions in
 * place of the full STAFF grant set. Other roles on the account are unaffected. The sets are fixed
 * in code and must never hold owner-only or critical permissions (see StaffPresetTest).
 */
public enum StaffPreset {
  /**
   * 검수: product review and reported items. Seller approval is not here: the spec keeps listing
   * approval with the owner (ADMIN).
   */
  REVIEW(Set.of("product:review", "seller:kyc:read", "trust:review:read")),
  /** CS: support lookup and support view, chat escalations, claims read. */
  CS(Set.of("admin:support:read", "chat:escalation:read", "admin:return:read"));

  private final Set<String> permissions;

  StaffPreset(Set<String> permissions) {
    this.permissions = permissions;
  }

  public Set<String> permissions() {
    return permissions;
  }

  /** Parses the wire value; null or blank means no preset. Unknown values are rejected. */
  public static Optional<StaffPreset> parse(String value) {
    if (value == null || value.isBlank()) {
      return Optional.empty();
    }
    return Optional.of(valueOf(value.trim()));
  }

  /** Permissions for an account: a preset replaces the STAFF grants, other roles keep theirs. */
  static Set<String> effective(
      Optional<StaffPreset> preset, Collection<String> staffGrants, Collection<String> others) {
    Set<String> base = preset.map(p -> p.permissions()).orElseGet(() -> Set.copyOf(staffGrants));
    return Stream.concat(base.stream(), others.stream()).collect(Collectors.toUnmodifiableSet());
  }
}
