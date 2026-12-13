package com.kovil.shared.crypto;

/**
 * Port: the key-encryption key (KEK) that wraps per-secret data keys. The local adapter holds an
 * AES-256 key from the environment; a KMS adapter implements the same three calls with
 * Encrypt/Decrypt on a customer-managed key, so the secret store does not change.
 */
public interface KeyEncryptionKeyProvider {

  /** Stable id of the current KEK, written into every envelope so rotation can find the old key. */
  String keyId();

  /** Wraps a raw data key. {@code aad} binds the wrap to its owner (the setting key). */
  byte[] wrap(byte[] dataKey, byte[] aad);

  /**
   * Unwraps a data key sealed under {@code keyId}. Throws IllegalStateException on any mismatch.
   */
  byte[] unwrap(String keyId, byte[] wrapped, byte[] aad);
}
