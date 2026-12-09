package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.ProductCheckInput;
import org.junit.jupiter.api.Test;

class ProhibitedWordRuleTest {

  private final ProhibitedWordRule rule = new ProhibitedWordRule();

  @Test
  void flagsProhibitedClaimCaseInsensitivelyInAnyField() {
    assertThat(rule.violation(new ProductCheckInput("GUARANTEED CURE tee", "", "", 0L, 0L)))
        .contains("PROHIBITED_WORD:guaranteed cure");
    assertThat(rule.violation(new ProductCheckInput("Tee", "Miracle Cure inside", "", 0L, 0L)))
        .contains("PROHIBITED_WORD:miracle cure");
    assertThat(rule.violation(new ProductCheckInput("Tee", "", "Kovil 완치 라인", 0L, 0L)))
        .contains("PROHIBITED_WORD:완치");
  }

  @Test
  void flagsThePrototypeExaggeratedClaim() {
    assertThat(rule.violation(new ProductCheckInput("Knit", "100% 캐시미어 효과 니트", "Kovil", 0L, 0L)))
        .contains("PROHIBITED_WORD:100% 캐시미어 효과");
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
