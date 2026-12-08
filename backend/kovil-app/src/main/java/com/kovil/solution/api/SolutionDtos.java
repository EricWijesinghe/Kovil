package com.kovil.solution.api;

import java.time.Instant;

/** Public response shapes of the seller solution integration. */
public final class SolutionDtos {

  private SolutionDtos() {}

  /** Sync counters shown on the Integration page. */
  public record SyncMetrics(int products, int stock, int tracking) {
    public static final SyncMetrics ZERO = new SyncMetrics(0, 0, 0);
  }

  /** NOT_CONNECTED when no row exists; CONNECTED or DISCONNECTED otherwise. */
  public record IntegrationView(
      String status,
      String solutionName,
      String apiKeyPrefix,
      Instant lastSyncAt,
      SyncMetrics metrics) {
    public static final IntegrationView NOT_CONNECTED =
        new IntegrationView("NOT_CONNECTED", null, null, null, SyncMetrics.ZERO);
  }

  /** The plaintext key is only ever in this response. */
  public record IssuedApiKey(String apiKey, String apiKeyPrefix) {}

  public record IssueKeyRequest(String solutionName) {}

  public record SyncErrorView(Instant occurredAt, String scope, String message) {}
}
