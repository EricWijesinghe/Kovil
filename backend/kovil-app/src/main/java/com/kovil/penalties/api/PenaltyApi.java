package com.kovil.penalties.api;

import java.time.Instant;

/** Port other modules use to record seller warnings and read the exposure restriction. */
public interface PenaltyApi {

  /** Records a warning once per (seller, kind, sourceRef); repeats are ignored. */
  void recordWarning(long sellerId, PenaltyKind kind, String sourceRef, Instant issuedAt);

  PenaltyDtos.StatusView status(long sellerId, Instant now);
}
