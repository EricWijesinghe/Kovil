package com.kovil.auth.internal;

import com.kovil.auth.api.OtpChannel;
import java.time.Instant;
import java.util.Optional;

/**
 * Port over otp_codes. Stores only HMAC hashes; destinations are blind-indexed, never plaintext.
 */
interface OtpStore {

  record Attempt(long id, String codeHash) {}

  void invalidateActive(String targetBidx);

  void insert(
      OtpChannel channel,
      String targetBidx,
      String codeHash,
      String ip,
      Instant now,
      Instant expiresAt);

  /**
   * Atomically counts one attempt against the newest live code and returns it. Empty when no live
   * code has attempts left (or none exists).
   */
  Optional<Attempt> claimAttempt(String targetBidx, Instant now, int maxAttempts);

  boolean hasActive(String targetBidx, Instant now);

  /** Marks the code used. False if it was already consumed by a concurrent request. */
  boolean consume(long id);
}
