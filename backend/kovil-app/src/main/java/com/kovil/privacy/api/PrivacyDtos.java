package com.kovil.privacy.api;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Wire types for privacy endpoints. */
public final class PrivacyDtos {

  private static final String VERSION_PATTERN = "^[0-9]+[.][0-9]+([.][0-9]+)?$";

  private PrivacyDtos() {}

  public record DocumentView(
      UUID id,
      String kind,
      String version,
      String title,
      String body,
      boolean required,
      Instant effectiveAt) {}

  public record DocumentStatus(
      UUID documentId, String kind, String version, boolean required, boolean accepted) {}

  public record ConsentStatus(
      List<DocumentStatus> documents, boolean reconsentRequired, String breachRunbookUrl) {}

  public record AcceptRequest(@NotEmpty List<@NotNull UUID> documentIds) {}

  /** reason is optional; when present it must be one of the withdrawal screen choices. */
  public record DeletionRequest(
      @AssertTrue boolean confirm,
      @Pattern(regexp = "NOT_USING|LEAVING_KOREA|DELIVERY_PROBLEM|OTHER") String reason) {}

  public record DeletionView(Instant requestedAt, Instant piiPurgeAfter) {}

  public record ExportView(
      UUID id, String status, Instant requestedAt, Instant expiresAt, String downloadUrl) {}

  public record PublishRequest(
      @NotBlank String kind,
      @NotBlank @Pattern(regexp = VERSION_PATTERN) String version,
      @NotBlank @Size(max = 200) String title,
      @NotBlank @Size(max = 100000) String body,
      boolean required,
      @NotNull Instant effectiveAt) {}

  public record TransferView(
      String vendor,
      String purpose,
      String destination,
      String dataItems,
      boolean disclosed,
      Instant disclosedAt) {}

  public record DisclosureRequest(
      @NotBlank @Size(max = 100) String vendor, @NotBlank @Size(max = 200) String contractRef) {}

  public record RetentionRuleView(
      String category, int retainMonths, String legalBasis, String description) {}
}
