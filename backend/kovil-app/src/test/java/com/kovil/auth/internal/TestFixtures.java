package com.kovil.auth.internal;

import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.CryptoProperties;
import java.time.Duration;
import java.util.Base64;

/** Shared test wiring: fixed keys, default TTLs, and a client info stub. */
final class TestFixtures {

  static final String KEY32 = Base64.getEncoder().encodeToString(new byte[32]);
  static final ClientInfo INFO = new ClientInfo("203.0.113.7", "device-1", "junit", "ko-KR");

  private TestFixtures() {}

  static AuthProperties authProperties() {
    return new AuthProperties(
        "{\"unused\":true}", "", null, null, null, null, Duration.ofMinutes(5), 5);
  }

  static BlindIndex blindIndex() {
    return new BlindIndex(new CryptoProperties(KEY32, KEY32));
  }
}
