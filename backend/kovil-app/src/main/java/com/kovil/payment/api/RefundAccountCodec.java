package com.kovil.payment.api;

import com.kovil.shared.crypto.FieldCipher;

/**
 * Seals a virtual-account refund account for storage (payment_refund, return_request); the bank and
 * holder never sit in plain text.
 */
public final class RefundAccountCodec {

  private static final String SEPARATOR = "|";

  private RefundAccountCodec() {}

  public static byte[] seal(FieldCipher cipher, RefundAccount account) {
    if (account == null) {
      return null;
    }
    return cipher.encrypt(
        String.join(SEPARATOR, account.bankCode(), account.accountNumber(), account.holderName()));
  }

  public static RefundAccount open(FieldCipher cipher, byte[] sealed) {
    if (sealed == null) {
      return null;
    }
    // RefundAccount validation forbids the separator inside any field, so the split is exact.
    String[] parts = cipher.decrypt(sealed).split(java.util.regex.Pattern.quote(SEPARATOR), -1);
    return new RefundAccount(parts[0], parts[1], parts[2]);
  }
}
