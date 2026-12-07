package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.notify.api.DeliveryException;
import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.CryptoProperties;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class UnsubscribeTokensTest {

  private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
  private final BlindIndex blindIndex = new BlindIndex(new CryptoProperties(KEY, KEY));
  private final UnsubscribeTokens tokens = new UnsubscribeTokens(blindIndex, "https://kovil.test");

  @Test
  void issuedTokenVerifiesToItsUser() {
    String token = tokens.token(42L);

    assertThat(tokens.verify(token)).contains(42L);
  }

  @Test
  void tamperedOrForeignTokensAreRejected() {
    String token = tokens.token(42L);
    String forged = "43." + token.substring(token.indexOf('.') + 1);

    assertThat(tokens.verify(forged)).isEmpty();
    assertThat(tokens.verify(token + "x")).isEmpty();
    assertThat(tokens.verify("42")).isEmpty();
    assertThat(tokens.verify("nope.abc")).isEmpty();
    assertThat(tokens.verify(null)).isEmpty();
  }

  @Test
  void linkUsesBaseUrlAndFailsClosedWhenUnset() {
    assertThat(tokens.link(7L)).startsWith("https://kovil.test/v1/notify/unsubscribe?token=7.");

    UnsubscribeTokens unset = new UnsubscribeTokens(blindIndex, " ");
    assertThatThrownBy(() -> unset.link(7L)).isInstanceOf(DeliveryException.class);
  }
}
