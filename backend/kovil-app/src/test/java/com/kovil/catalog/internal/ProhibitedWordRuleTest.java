package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.ProductCheckInput;
import org.junit.jupiter.api.Test;

class ProhibitedWordRuleTest {

  private final ProhibitedWordRule rule = new ProhibitedWordRule();

  @Test
  void flagsProhibitedClaimCaseInsensitivelyInAnyField() {
    assertThat(rule.violation(new ProductCheckInput("GUARANTEED CURE tee", "", "", 0L, 0L)))
        .contains("PROHIBITED_WORD");
    assertThat(rule.violation(new ProductCheckInput("Tee", "Miracle Cure inside", "", 0L, 0L)))
        .contains("PROHIBITED_WORD");
    assertThat(rule.violation(new ProductCheckInput("Tee", "", "Kovil 완치 라인", 0L, 0L)))
        .contains("PROHIBITED_WORD");
  }

  @Test
  void passesOrdinaryCopy() {
    assertThat(
            rule.violation(
                new ProductCheckInput("Linen shirt", "Breathable cotton", "Kovil", 0L, 0L)))
        .isEmpty();
  }

  @Test
  void nullFieldsAreTreatedAsEmpty() {
    assertThat(rule.violation(new ProductCheckInput(null, null, null, 0L, 0L))).isEmpty();
  }
}
