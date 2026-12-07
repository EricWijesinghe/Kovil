package com.kovil.telecom.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Request and response shapes for telecom listings, orders, partner callbacks and admin. */
public final class TelecomDtos {

  /** Visa class codes such as D-2, E-7, F-5. Free text is rejected at the boundary. */
  public static final String VISA_PATTERN = "^[A-Z]-?[0-9]{1,2}$";

  private TelecomDtos() {}

  public enum ArcStatus {
    HOLDER,
    APPLYING,
    NONE
  }

  public enum ProductKind {
    USIM,
    ESIM
  }

  /** Eligibility answers. The partner verifies documents; KOVIL only filters on these answers. */
  public record Applicant(
      @NotNull @Pattern(regexp = VISA_PATTERN) String visaType,
      @Min(0) @Max(3650) int stayDays,
      @NotNull ArcStatus arcStatus) {}

  /** {@code eligible} and {@code ineligibleReasons} are null when no applicant was given. */
  public record ListingView(
      UUID id,
      String partnerCode,
      String partnerName,
      String sku,
      ProductKind productKind,
      String fulfillment,
      String title,
      Integer dataMb,
      int validityDays,
      long priceKrw,
      int activationMinutes,
      Boolean eligible,
      List<String> ineligibleReasons) {}

  public record OrderRequest(@NotNull UUID listingId, @Valid @NotNull Applicant applicant) {}

  public record OrderView(
      UUID id,
      UUID listingId,
      String status,
      long priceKrw,
      String partnerRef,
      Instant createdAt) {}

  public record PartnerConfigRequest(
      Boolean enabled,
      @Pattern(regexp = "^https://\\S{1,2000}$") String handoffUrl,
      @Size(min = 32, max = 256) String webhookSecret) {}

  public record PartnerView(
      String code,
      String name,
      boolean enabled,
      boolean handoffConfigured,
      boolean secretConfigured) {}

  public record ListingCreateRequest(
      @NotBlank @Size(min = 3, max = 64) String sku,
      @NotNull ProductKind productKind,
      @NotBlank @Size(max = 200) String title,
      @Min(0) Integer dataMb,
      @Min(1) @Max(365) int validityDays,
      @Min(0) long priceKrw,
      @Min(0) @Max(10080) int activationMinutes,
      List<@Pattern(regexp = VISA_PATTERN) String> allowedVisaTypes,
      @Min(0) int minStayDays,
      boolean arcRequired,
      @Min(0) long commissionKrw,
      @Min(1) long cpaCapKrw) {}

  public record ListingActiveRequest(boolean active) {}

  public record CommissionSummary(
      String partnerCode, long receivableOpenKrw, long payableOpenKrw) {}
}
