package com.kovil.auth.internal;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import com.kovil.shared.id.Ids;
import java.time.Duration;
import java.util.Optional;

/**
 * One-time passkey challenges with a 5 min TTL. take() removes the entry atomically, so a challenge
 * can be spent once. shortcut: in-memory per instance; move to Postgres or Redis before running
 * more than one replica.
 */
class PasskeyChallenges {

  static final Duration TTL = Duration.ofMinutes(5);
  private static final long MAX_PENDING = 10_000L;

  /** userId is the account a registration challenge belongs to; null for sign-in challenges. */
  record Pending(String id, byte[] challenge, Long userId) {}

  private final Cache<String, Pending> pending;

  PasskeyChallenges(Ticker ticker) {
    this.pending =
        Caffeine.newBuilder().maximumSize(MAX_PENDING).expireAfterWrite(TTL).ticker(ticker).build();
  }

  Pending issue(Long userId) {
    Pending issued =
        new Pending(Ids.newUuidV7().toString(), PasskeyCeremony.newChallenge(), userId);
    pending.put(issued.id(), issued);
    return issued;
  }

  Optional<Pending> take(String id) {
    return Optional.ofNullable(pending.asMap().remove(id));
  }
}
