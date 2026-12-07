package com.kovil.settlement.api;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One ledger-versus-provider mismatch for a sale day. delta = provider - ledger. */
public record ReconBreakView(
    UUID id,
    LocalDate businessDay,
    String kind,
    long ledgerKrw,
    long providerKrw,
    long deltaKrw,
    String status,
    Instant detectedAt) {}
