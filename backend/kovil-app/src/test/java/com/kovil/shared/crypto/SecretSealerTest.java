package com.kovil.shared.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class SecretSealerTest {

  private static final byte[] DATA_KEY = new byte[32];
  private static final String KEK_B64 = Base64.getEncoder().encodeToString(filled(7));
  private static final String KEY = "integrations.juso.confm_key";
  private static final String OTHER = "integrations.maps.kakao_api_key";

  private final FieldCipher legacy = new FieldCipher(() -> new SecretKeySpec(DATA_KEY, "AES"));
  private final LocalKeyEncryptionKeyProvider kek =
      new LocalKeyEncryptionKeyProvider(KEK_B64, "", null);
  private final SecretSealer sealer = new SecretSealer(kek, legacy);

  @Test
  void sealsWithAFreshDataKeyPerValueAndOpensBack() {
    byte[] a = sealer.seal(KEY, "devkey-ABCD1234");
    byte[] b = sealer.seal(KEY, "devkey-ABCD1234");

    assertThat(a[0]).isEqualTo(SecretSealer.VERSION);
    assertThat(a).isNotEqualTo(b);
    assertThat(new String(a, StandardCharsets.ISO_8859_1)).doesNotContain("devkey");
    assertThat(sealer.open(KEY, a)).isEqualTo("devkey-ABCD1234");
    assertThat(sealer.open(KEY, b)).isEqualTo("devkey-ABCD1234");
  }

  @Test
  void envelopeIsBoundToItsSettingKey() {
    byte[] sealed = sealer.seal(KEY, "devkey-ABCD1234");

    assertThatThrownBy(() -> sealer.open(OTHER, sealed)).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void tamperedEnvelopeFailsToOpen() {
    byte[] sealed = sealer.seal(KEY, "devkey-ABCD1234");
    byte[] flipped = Arrays.copyOf(sealed, sealed.length);
    flipped[flipped.length - 1] ^= 1;

    assertThatThrownBy(() -> sealer.open(KEY, flipped)).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> sealer.open(KEY, Arrays.copyOf(sealed, 10)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void aDifferentKeyEncryptionKeyCannotOpen() {
    byte[] sealed = sealer.seal(KEY, "devkey-ABCD1234");
    SecretSealer other =
        new SecretSealer(
            new LocalKeyEncryptionKeyProvider(
                Base64.getEncoder().encodeToString(filled(9)), "", null),
            legacy);

    assertThatThrownBy(() -> other.open(KEY, sealed)).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void opensLegacyFieldCipherEnvelopes() {
    byte[] v1 = legacy.encrypt("old-secret");

    assertThat(sealer.open(KEY, v1)).isEqualTo("old-secret");
    assertThat(sealer.isCurrent(v1)).isFalse();
    assertThat(sealer.isCurrent(sealer.seal(KEY, "x"))).isTrue();
  }

  @Test
  void localKekDerivesFromTheDataKeyWhenUnset() {
    LocalKeyEncryptionKeyProvider derived =
        new LocalKeyEncryptionKeyProvider("", "", Base64.getEncoder().encodeToString(DATA_KEY));
    SecretSealer s = new SecretSealer(derived, legacy);

    assertThat(s.open(KEY, s.seal(KEY, "v"))).isEqualTo("v");
    assertThat(derived.keyId()).startsWith("local:").isNotEqualTo(kek.keyId());
  }

  @Test
  void localKekRejectsAShortKey() {
    assertThatThrownBy(() -> new LocalKeyEncryptionKeyProvider("AAAA", "", null))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void previousKeysStillOpenAfterRotation() {
    byte[] sealed = sealer.seal(KEY, "devkey-ABCD1234");
    String newKek = Base64.getEncoder().encodeToString(filled(11));
    SecretSealer rotated =
        new SecretSealer(new LocalKeyEncryptionKeyProvider(newKek, KEK_B64, null), legacy);

    assertThat(rotated.open(KEY, sealed)).isEqualTo("devkey-ABCD1234");
    assertThat(rotated.isCurrent(sealed)).isFalse();
    assertThat(rotated.isCurrent(rotated.seal(KEY, "x"))).isTrue();
  }

  @Test
  void explicitKekStillOpensEnvelopesSealedUnderTheDerivedKey() {
    String dataKey = Base64.getEncoder().encodeToString(DATA_KEY);
    SecretSealer derived =
        new SecretSealer(new LocalKeyEncryptionKeyProvider("", "", dataKey), legacy);
    byte[] sealed = derived.seal(KEY, "v");
    SecretSealer explicit =
        new SecretSealer(new LocalKeyEncryptionKeyProvider(KEK_B64, "", dataKey), legacy);

    assertThat(explicit.open(KEY, sealed)).isEqualTo("v");
  }

  private static byte[] filled(int b) {
    byte[] bytes = new byte[32];
    Arrays.fill(bytes, (byte) b);
    return bytes;
  }
}
