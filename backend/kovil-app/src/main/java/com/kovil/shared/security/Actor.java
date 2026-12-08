package com.kovil.shared.security;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

/**
 * The authenticated caller. Principal name is the internal user id; roles come from ROLE_*
 * authorities that the auth filter loads from user_role.
 */
public record Actor(long userId, Set<Role> roles) {

  private static final String ROLE_PREFIX = "ROLE_";

  public static Actor from(Authentication authentication) {
    return new Actor(Long.parseLong(authentication.getName()), rolesOf(authentication));
  }

  /** Roles carried as ROLE_* authorities on the authentication. */
  public static Set<Role> rolesOf(Authentication authentication) {
    Set<Role> roles = EnumSet.noneOf(Role.class);
    for (GrantedAuthority a : authentication.getAuthorities()) {
      String name = a.getAuthority();
      if (name.startsWith(ROLE_PREFIX)) {
        roles.add(Role.valueOf(name.substring(ROLE_PREFIX.length())));
      }
    }
    return roles;
  }

  public Optional<Role> highestRole() {
    return roles.stream().min(java.util.Comparator.naturalOrder());
  }

  public boolean hasRole(Role role) {
    return roles.contains(role);
  }
}
