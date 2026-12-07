package com.kovil.shared.crypto;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/** Local adapter: the data key comes from the validated {@code KOVIL_DATA_KEY} setting. */
@Component
public final class LocalDataKeyProvider implements DataKeyProvider {

  private final SecretKey key;

  public LocalDataKeyProvider(CryptoProperties properties) {
    byte[] raw =
        CryptoProperties.decodeKey(
            "kovil.crypto.data-key",
            properties.dataKey(),
            CryptoProperties.AES_256_BYTES,
            CryptoProperties.AES_256_BYTES);
    this.key = new SecretKeySpec(raw, "AES");
  }

  @Override
  public SecretKey currentKey() {
    return key;
  }
}
