package com.kovil.translation.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.translation.api.TranslationProvider;
import org.junit.jupiter.api.Test;

class FakeTranslationProviderTest extends TranslationProviderContractTest {

  @Override
  protected TranslationProvider provider() {
    return new FakeTranslationProvider();
  }

  @Test
  void isEnabledByDefault() {
    assertThat(provider().enabled()).isTrue();
  }
}
