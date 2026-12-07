package com.kovil.seller.api;

import java.time.Instant;
import java.util.UUID;

/** Request and response shapes for the seller module (openapi.yaml schemas). */
public final class SellerDtos {

  private SellerDtos() {}

  public record Address(String road, String detail, String postalCode) {}

  public record ApplicationDraft(
      String businessType,
      String displayName,
      String regNo,
      String salesRegNo,
      String representative,
      String contact,
      Address address) {}

  public record ApplicationView(
      UUID id, String status, String reviewNote, Instant submittedAt, Instant updatedAt) {}

  public record ProfileView(
      String displayName,
      String businessType,
      String businessNoMasked,
      String salesRegNoMasked,
      String kycStatus,
      String tier,
      String payoutStatus) {}

  public record AdminSellerItem(UUID id, String shopName, String kyc, Instant createdAt) {}

  public record RejectRequest(String reason) {}
}
