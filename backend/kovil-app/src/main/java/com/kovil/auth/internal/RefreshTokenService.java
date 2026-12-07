package com.kovil.auth.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Opaque rotating refresh tokens grouped in families. Presenting an already-used token means the
 * token leaked: the whole family is revoked and the attempt is logged as REUSE_DETECTED.
 */
@Service
class RefreshTokenService {

  static final int TOKEN_BYTES = 32;

  record Rotated(long userId, UUID family, Audience audience, String nextToken) {}

  private final RefreshTokenStore store;
  private final LoginEvents events;
  private final AuthProperties properties;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  RefreshTokenService(
      RefreshTokenStore store, LoginEvents events, AuthProperties properties, Clock clock) {
    this.store = store;
    this.events = events;
    this.properties = properties;
    this.clock = clock;
  }

  String issue(long userId, UUID family, Audience audience, ClientInfo info) {
    String raw = newToken();
    Instant now = clock.instant();
    Duration ttl =
        audience == Audience.STAFF ? properties.staffRefreshTtl() : properties.customerRefreshTtl();
    store.insert(
        new RefreshTokenStore.NewToken(userId, family, hash(raw), audience, now.plus(ttl), info),
        now);
    return raw;
  }

  Rotated rotate(String raw, ClientInfo info) {
    RefreshTokenStore.StoredToken token =
        store.findByHash(hash(raw)).orElseThrow(RefreshTokenService::invalid);
    if (token.used()) {
      store.revokeFamily(token.family());
      events.record(
          token.userId(), LoginEvents.Method.REFRESH, LoginEvents.Outcome.REUSE_DETECTED, info);
      throw invalid();
    }
    if (token.revoked() || !token.expiresAt().isAfter(clock.instant())) {
      throw invalid();
    }
    if (!store.markUsed(token.id(), clock.instant())) {
      // Lost a race with a concurrent rotation of the same token: treat it as reuse.
      store.revokeFamily(token.family());
      throw invalid();
    }
    String next = issue(token.userId(), token.family(), token.audience(), info);
    return new Rotated(token.userId(), token.family(), token.audience(), next);
  }

  void revokeFamily(UUID family) {
    store.revokeFamily(family);
  }

  void revokeAllForUser(long userId) {
    store.revokeAllForUser(userId);
  }

  static String hash(String raw) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }

  private String newToken() {
    byte[] bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private static ApiException invalid() {
    return new ApiException(
        HttpStatus.UNAUTHORIZED, ErrorCode.REFRESH_INVALID, "Invalid refresh token");
  }
}
