package com.kovil.address.internal;

/** Write model: sealed PII plus plaintext columns, ready for INSERT or UPDATE. */
record AddressFields(
    String countryCode,
    byte[] recipientEnc,
    byte[] phoneEnc,
    byte[] roadKoEnc,
    byte[] roadEnEnc,
    byte[] detailEnc,
    String postalCode,
    boolean isDefault) {}
