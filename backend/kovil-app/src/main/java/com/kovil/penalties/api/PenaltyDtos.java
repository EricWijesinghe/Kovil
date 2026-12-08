package com.kovil.penalties.api;

import java.time.Instant;
import java.util.List;

public final class PenaltyDtos {

  private PenaltyDtos() {}

  public record WarningView(PenaltyKind kind, Instant issuedAt) {}

  /**
   * Seller penalty status. warnings are newest first. warningsTowardNext counts warnings since the
   * last 3-strike restriction. restrictedUntil is null when no restriction is active.
   */
  public record StatusView(
      boolean restricted,
      Instant restrictedUntil,
      int warningsTowardNext,
      int threshold,
      List<WarningView> warnings) {}
}
