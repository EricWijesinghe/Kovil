package com.kovil.shared.idempotency;

/** {@code replayed} is true when the stored response was returned instead of running the action. */
public record IdempotencyOutcome(StoredResponse response, boolean replayed) {}
