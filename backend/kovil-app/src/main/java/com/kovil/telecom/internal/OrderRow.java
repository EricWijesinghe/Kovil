package com.kovil.telecom.internal;

import java.time.OffsetDateTime;
import java.util.UUID;

record OrderRow(
    UUID id,
    long userId,
    UUID listingId,
    UUID partnerId,
    long priceKrw,
    long commissionKrw,
    String status,
    String partnerRef,
    OffsetDateTime createdAt) {}
