package com.kovil.user.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Support-screen wire shapes. Every personal field here is already masked. */
public final class SupportLookupDtos {

  private SupportLookupDtos() {}

  public record UserSearchHit(
      UUID id,
      String displayName,
      String emailMasked,
      String phoneMasked,
      Instant joinedAt,
      long orderCount) {}

  public record SupportUserView(
      UUID id,
      String displayName,
      String phoneMasked,
      String emailMasked,
      List<String> roles,
      String status,
      List<LookupOrder> orders,
      List<LookupTicket> tickets,
      List<LookupSanction> sanctions,
      List<LookupConsent> consents) {}

  public record LookupOrder(UUID id, String status, long totalKrw, Instant placedAt) {}

  public record LookupTicket(UUID id, String subject, String status, Instant updatedAt) {}

  public record LookupSanction(
      UUID id,
      UUID userId,
      String type,
      String status,
      String reason,
      Instant issuedAt,
      Instant expiresAt,
      String appealNote) {}

  public record LookupConsent(String purpose, boolean granted, Instant recordedAt) {}
}
