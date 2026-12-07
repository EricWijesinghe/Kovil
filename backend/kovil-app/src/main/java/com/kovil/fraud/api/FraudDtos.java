package com.kovil.fraud.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Request and response shapes for fraud review and the ops brief. Hashes only, never raw IP or
 * device ids.
 */
public final class FraudDtos {

  /** Checkout signals. Hashes are lowercase hex SHA-256 computed by the caller. */
  public record AssessRequest(
      UUID orderId, String deviceHash, String ipHash, String ipCountry, String billingCountry) {}

  public record AssessmentView(
      UUID id,
      UUID orderId,
      int riskScore,
      FraudAction action,
      List<String> signals,
      Instant createdAt) {}

  public record ReviewView(
      UUID id,
      UUID assessmentId,
      UUID orderId,
      int riskScore,
      FraudAction action,
      String status,
      Instant createdAt,
      Instant decidedAt) {}

  /** decision is APPROVE or BLOCK. */
  public record DecisionRequest(String decision, String note) {}

  public record BriefView(String day, String summary, String source, Instant createdAt) {}

  private FraudDtos() {}
}
