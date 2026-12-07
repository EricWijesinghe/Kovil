package com.kovil.notify.internal;

import com.kovil.shared.crypto.FieldCipher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Reads contact points from the encrypted columns on {@code users}. Plaintext never leaves here.
 */
@Component
class RecipientDirectory {

  private final JdbcClient jdbc;
  private final FieldCipher cipher;

  RecipientDirectory(JdbcClient jdbc, FieldCipher cipher) {
    this.jdbc = jdbc;
    this.cipher = cipher;
  }

  Recipient find(long userId) {
    return jdbc.sql("SELECT phone_enc, email_enc, locale FROM users WHERE id = :id")
        .param("id", userId)
        .query(
            (rs, row) ->
                new Recipient(
                    decrypt(rs.getBytes("phone_enc")),
                    decrypt(rs.getBytes("email_enc")),
                    rs.getString("locale")))
        .single();
  }

  private String decrypt(byte[] envelope) {
    return envelope == null ? null : cipher.decrypt(envelope);
  }
}
