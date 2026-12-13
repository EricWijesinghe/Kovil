package com.kovil.user.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Response shapes for the admin user endpoints. Contacts are masked; ids are public UUIDs. */
public final class UserLookupDtos {

  private UserLookupDtos() {}

  /**
   * Admin account row (ADMIN and DEVELOPER list). lastAction is the latest audit action (90 days).
   */
  public record AdminUserDto(
      UUID id,
      String displayName,
      String phoneMasked,
      String emailMasked,
      List<String> roles,
      String status,
      boolean twoFactorEnabled,
      String lastAction,
      Instant lastActionAt,
      String staffPreset) {}

  /** Support search hit: masked contacts, join time, order count, nationality code (or null). */
  public record UserSearchHit(
      UUID id,
      String displayName,
      String phoneMasked,
      String emailMasked,
      Instant joinedAt,
      long orderCount,
      String nationalityCode) {}

  /** Support view of one account. */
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

  /** type is the trust SanctionKind name; status is ACTIVE or LIFTED. */
  public record LookupSanction(
      UUID id, String type, String status, String reason, Instant issuedAt, Instant expiresAt) {}

  public record LookupConsent(String purpose, boolean granted, Instant recordedAt) {}
}
