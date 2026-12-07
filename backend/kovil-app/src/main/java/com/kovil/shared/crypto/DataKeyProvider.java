package com.kovil.shared.crypto;

import javax.crypto.SecretKey;

/**
 * Port: source of the AES-256 data key. Local adapter reads the env var; production adapter wraps a
 * KMS-managed key (P3). shortcut: no per-record DEK wrapping yet, the port returns the data key.
 */
public interface DataKeyProvider {

  SecretKey currentKey();
}
