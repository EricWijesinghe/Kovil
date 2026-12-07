package com.kovil.telecom.internal;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Listing joined with its partner. {@code allowedVisaCsv} is null when any visa is accepted. */
record ListingRow(
    UUID id,
    UUID partnerId,
    String partnerCode,
    String partnerName,
    String sku,
    String productKind,
    String title,
    Integer dataMb,
    int validityDays,
    long priceKrw,
    int activationMinutes,
    String allowedVisaCsv,
    int minStayDays,
    boolean arcRequired,
    long commissionKrw,
    long cpaCapKrw,
    boolean partnerEnabled,
    boolean active) {

  boolean orderable() {
    return active && partnerEnabled;
  }

  List<String> allowedVisas() {
    return allowedVisaCsv == null || allowedVisaCsv.isEmpty()
        ? List.of()
        : Arrays.asList(allowedVisaCsv.split(","));
  }
}
