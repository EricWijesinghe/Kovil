package com.kovil.payment.internal;

import com.kovil.payment.api.RefundAccount;
import com.kovil.shared.crypto.FieldCipher;

/**
 * Seals a virtual-account refund account for payment_refund; the bank and holder never sit in plain
 * text.
 */
final class RefundAccountCodec {

  private static final String SEPARATOR = "|";

  private RefundAccountCodec() {}

  static byte[] seal(FieldCipher cipher, RefundAccount account) {
    if (account == null) {
      return null;
    }
    return cipher.encrypt(
        String.join(SEPARATOR, account.bankCode(), account.accountNumber(), account.holderName()));
  }

  static RefundAccount open(FieldCipher cipher, byte[] sealed) {
    if (sealed == null) {
      return null;
    }
    // RefundAccount validation forbids the separator inside any field, so the split is exact.
    String[] parts = cipher.decrypt(sealed).split("\\|", -1);
    return new RefundAccount(parts[0], parts[1], parts[2]);
  }
}
