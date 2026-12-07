package com.kovil.sellerassist.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PolicyScannerTest {

  @Test
  void flagsCounterfeitAndProhibitedWordingAcrossLocales() {
    assertThat(PolicyScanner.scan("Super copy bag").get(0).code()).isEqualTo("COUNTERFEIT_TERM");
    assertThat(PolicyScanner.scan("짝퉁 가방")).hasSize(1);
    assertThat(PolicyScanner.scan("ma túy")).extracting("code").containsExactly("PROHIBITED_ITEM");
  }

  @Test
  void cleanTextHasNoFlags() {
    assertThat(PolicyScanner.scan("Linen shirt, beige")).isEmpty();
  }
}
