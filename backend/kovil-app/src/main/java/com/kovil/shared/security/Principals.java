package com.kovil.shared.security;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Reads the caller from a validated access token. The subject is the public UUID, never the BIGINT.
 */
public final class Principals {

  static final String ROLES_CLAIM = "roles";

  private Principals() {}

  public static UUID publicId(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }

  public static boolean hasRole(Jwt jwt, Role role) {
    List<String> roles = jwt.getClaimAsStringList(ROLES_CLAIM);
    return roles != null && roles.contains(role.name());
  }
}
