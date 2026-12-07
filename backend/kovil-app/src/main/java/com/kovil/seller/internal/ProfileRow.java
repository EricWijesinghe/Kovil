package com.kovil.seller.internal;

import java.time.Instant;
import java.util.UUID;

record ProfileRow(
    long userId,
    UUID publicId,
    String shopName,
    String businessType,
    byte[] regNoEnc,
    byte[] salesRegNoEnc,
    String kycStatus,
    String tier,
    String payoutStatus,
    Instant createdAt,
    SealedIdentity identity) {}
