package com.kovil.translation.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.translation.api.TranslationProvider;
import org.junit.jupiter.api.Test;

/** Contract every TranslationProvider adapter must satisfy. Adapters extend this and supply one. */
abstract class TranslationProviderContractTest {

  protected abstract TranslationProvider provider();

  @Test
  void keepsPlaceholderTokensIntact() {
    String masked = "Ship " + PlaceholderMasker.token(0) + " today";

    String translated = provider().translate(masked, "ko");

    assertThat(translated).contains(PlaceholderMasker.token(0));
  }

  @Test
  void returnsNonBlankTextForNonBlankInput() {
    assertThat(provider().translate("Soft cotton shirt", "en")).isNotBlank();
  }
}
