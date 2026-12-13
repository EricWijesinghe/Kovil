package com.kovil.auth.internal;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.kovil.rbac.RolePermissionService;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.time.Duration;
import java.util.UUID;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Access tokens carry the public user UUID in sub. Actor expects the internal BIGINT id as the
 * principal name, so resolve it here. Only ACTIVE accounts pass; short cache TTL bounds how long a
 * suspended account keeps working.
 */
class SubjectPrincipalConverter implements Converter<Jwt, AbstractAuthenticationToken> {

  private static final long CACHE_MAX_ENTRIES = 10_000L;
  private static final Duration CACHE_TTL = Duration.ofSeconds(30);

  private final UserAccounts accounts;
  private final RolePermissionService perms;
  private final Cache<UUID, Long> activeIds =
      Caffeine.newBuilder().maximumSize(CACHE_MAX_ENTRIES).expireAfterWrite(CACHE_TTL).build();

  SubjectPrincipalConverter(UserAccounts accounts, RolePermissionService perms) {
    this.accounts = accounts;
    this.perms = perms;
  }

  @Override
  public AbstractAuthenticationToken convert(Jwt jwt) {
    long internalId = internalId(publicIdOf(jwt.getSubject()));
    return new JwtAuthenticationToken(
        jwt, SecurityConfig.authorities(jwt, perms, internalId), String.valueOf(internalId));
  }

  private long internalId(UUID publicId) {
    Long cached = activeIds.getIfPresent(publicId);
    if (cached != null) {
      return cached;
    }
    UserAccount account =
        accounts
            .findByPublicId(publicId)
            .filter(a -> a.status() == UserStatus.ACTIVE)
            .orElseThrow(() -> new InvalidBearerTokenException("Unknown or inactive subject"));
    activeIds.put(publicId, account.id());
    return account.id();
  }

  private static UUID publicIdOf(String subject) {
    if (subject == null) {
      throw new InvalidBearerTokenException("Missing subject");
    }
    try {
      return UUID.fromString(subject);
    } catch (IllegalArgumentException e) {
      throw new InvalidBearerTokenException("Malformed subject");
    }
  }
}
