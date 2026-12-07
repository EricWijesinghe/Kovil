package com.kovil.seller.internal;

/** Sealed representative, contact and address columns (one envelope per field). */
record SealedIdentity(
    byte[] representative, byte[] contact, byte[] road, byte[] detail, byte[] postal) {}
