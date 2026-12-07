package com.kovil.fit.internal;

import com.kovil.shared.crypto.FieldCipher;
import org.springframework.stereotype.Component;

/** Body metrics through the shared envelope cipher. Null stays null. */
@Component
final class FitCrypto {

  private final FieldCipher cipher;

  FitCrypto(FieldCipher cipher) {
    this.cipher = cipher;
  }

  byte[] seal(Integer metric) {
    return metric == null ? null : cipher.encrypt(String.valueOf(metric));
  }

  Integer open(byte[] sealed) {
    return sealed == null ? null : Integer.valueOf(cipher.decrypt(sealed));
  }
}
