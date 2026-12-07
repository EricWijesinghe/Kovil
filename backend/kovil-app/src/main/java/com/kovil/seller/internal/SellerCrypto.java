package com.kovil.seller.internal;

import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.FieldCipher;
import org.springframework.stereotype.Component;

/** Seller PII through the shared envelope cipher and blind index (ADR-039). Null stays null. */
@Component
class SellerCrypto {

  private static final String REG_NO_DOMAIN = "seller.reg_no";

  private final FieldCipher cipher;
  private final BlindIndex blindIndex;

  SellerCrypto(FieldCipher cipher, BlindIndex blindIndex) {
    this.cipher = cipher;
    this.blindIndex = blindIndex;
  }

  byte[] seal(String plaintext) {
    return plaintext == null ? null : cipher.encrypt(plaintext);
  }

  String open(byte[] sealed) {
    return sealed == null ? null : cipher.decrypt(sealed);
  }

  String regNoBlindIndex(String regNo) {
    return blindIndex.of(REG_NO_DOMAIN, regNo);
  }
}
