package com.kovil.seller.internal;

import java.util.UUID;

/** Values written to seller_application and, on approval, seller_profiles. PII already sealed. */
record SellerFields(
    UUID publicId,
    long userId,
    String displayName,
    String businessType,
    byte[] regNoEnc,
    String regNoBidx,
    byte[] salesRegNoEnc,
    byte[] contactPhoneEnc,
    String integrationSolution,
    SealedIdentity identity) {}
