package com.kovil.address.internal;

import com.kovil.shared.crypto.FieldCipher;
import org.springframework.stereotype.Component;

/** Address PII through the shared envelope cipher (ADR-039). Null stays null. */
@Component
final class AddressCrypto {

  private final FieldCipher cipher;

  AddressCrypto(FieldCipher cipher) {
    this.cipher = cipher;
  }

  byte[] seal(String plaintext) {
    return plaintext == null ? null : cipher.encrypt(plaintext);
  }

  String open(byte[] sealed) {
    return sealed == null ? null : cipher.decrypt(sealed);
  }
}
