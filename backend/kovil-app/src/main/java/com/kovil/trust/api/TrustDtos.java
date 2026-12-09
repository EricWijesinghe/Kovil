package com.kovil.trust.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Request and response bodies for trust and safety. Ids are public UUIDs only. */
public final class TrustDtos {

  private TrustDtos() {}

  public enum SubjectType {
    PRODUCT,
    USER
  }

  public enum ReportDecision {
    DISMISS,
    ACTION
  }

  public enum AppealDecision {
    UPHELD,
    OVERTURNED
  }

  public enum ReportStatus {
    OPEN,
    ACTIONED,
    DISMISSED
  }

  public enum TakedownStatus {
    RECEIVED,
    REMOVED,
    COUNTER_NOTICED,
    RESTORED,
    REJECTED
  }

  public enum RightsBasis {
    COPYRIGHT,
    TRADEMARK
  }

  public record ReportRequest(
      @NotNull SubjectType subjectType,
      @NotNull UUID targetPublicId,
      @NotNull TrustReason reason,
      @Size(max = 1000) String detail) {}

  public record ReportView(
      UUID id,
      SubjectType subjectType,
      UUID targetPublicId,
      TrustReason reason,
      ReportStatus status,
      Instant createdAt) {}

  public record ReportDecisionRequest(
      @NotNull ReportDecision decision,
      SanctionKind kind,
      @Size(max = 500) String reason,
      Instant expiresAt,
      /**
       * Coded takedown reason (catalog TakedownReason name); required for PRODUCT LISTING_REMOVAL.
       */
      @Size(max = 40) String takedownReason) {}

  public record SanctionRequest(
      @NotNull SubjectType subjectType,
      @NotNull UUID targetPublicId,
      @NotNull SanctionKind kind,
      @NotBlank @Size(max = 500) String reason,
      Instant expiresAt) {}

  public record SanctionView(
      UUID id,
      SubjectType subjectType,
      UUID targetPublicId,
      SanctionKind kind,
      String status,
      Instant startsAt,
      Instant expiresAt) {}

  public record AppealRequest(@NotBlank @Size(max = 2000) String body) {}

  public record AppealView(UUID id, UUID sanctionId, String status, Instant createdAt) {}

  public record AppealDecisionRequest(@NotNull AppealDecision decision) {}

  public record TakedownNotice(
      @NotBlank @Size(max = 100) String claimantName,
      @NotBlank @Size(max = 254) String claimantEmail,
      @NotNull RightsBasis rightsBasis,
      @NotBlank @Size(max = 500) String workRef,
      @NotNull UUID productPublicId,
      boolean goodFaithAttested) {}

  public record TakedownView(
      UUID id,
      UUID productPublicId,
      TakedownStatus status,
      RightsBasis rightsBasis,
      Instant createdAt,
      Instant restoreAfter) {}

  public record CounterNoticeRequest(
      @NotBlank @Size(max = 2000) String statement, boolean consentJurisdiction) {}
}
