package com.kovil.translation.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TranslationPropertiesTest {

  @Test
  void defaultsToDormantProviderSoNoFakeTextReachesUsers() {
    assertThat(new TranslationProperties(null).provider()).isEqualTo("none");
    assertThat(new TranslationProperties(" ").provider()).isEqualTo("none");
  }
}
