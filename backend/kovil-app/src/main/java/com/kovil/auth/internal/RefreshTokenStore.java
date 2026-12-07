package com.kovil.auth.internal;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Port over refresh_tokens. Only SHA-256 hashes of the opaque tokens are stored. */
interface RefreshTokenStore {

  record NewToken(
      long userId,
      UUID family,
      String hash,
      Audience audience,
      Instant expiresAt,
      ClientInfo info) {}

  record StoredToken(
      long id,
      long userId,
      UUID family,
      Audience audience,
      boolean revoked,
      boolean used,
      Instant expiresAt) {}

  void insert(NewToken token, Instant createdAt);

  Optional<StoredToken> findByHash(String hash);

  /** Atomically marks an unused token as used. False when another request got there first. */
  boolean markUsed(long id, Instant usedAt);

  void revokeFamily(UUID family);

  void revokeAllForUser(long userId);
}
