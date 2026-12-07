package com.kovil.address.internal;

import java.util.UUID;

/** One address row as stored: PII columns are sealed envelopes. */
record AddressRow(
    long id,
    UUID publicId,
    long userId,
    String countryCode,
    byte[] recipientEnc,
    byte[] phoneEnc,
    byte[] roadKoEnc,
    byte[] roadEnEnc,
    byte[] detailEnc,
    String postalCode,
    boolean isDefault) {}
