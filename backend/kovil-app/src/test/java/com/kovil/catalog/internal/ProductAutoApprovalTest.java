package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.ProductCheckInput;
import com.kovil.catalog.api.ProductValidationRule;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProductAutoApprovalTest {

  private static final ProductCheckInput INPUT =
      new ProductCheckInput("Linen shirt", "Soft", "Kovil", 0L, 0L);

  @Test
  void noRulesMeansAutoApproved() {
    assertThat(new ProductAutoApproval(List.of()).violations(INPUT)).isEmpty();
  }

  @Test
  void allRulesPassingMeansAutoApproved() {
    ProductAutoApproval approval = new ProductAutoApproval(List.of(passing(), passing()));

    assertThat(approval.violations(INPUT)).isEmpty();
  }

  @Test
  void everyFailingRuleIsReportedInRuleOrder() {
    ProductValidationRule labels = input -> Optional.of("LABEL_MISSING:ingredients");
    ProductValidationRule passing = passing();
    ProductValidationRule images = input -> Optional.of("MISSING_IMAGE");

    List<String> violations =
        new ProductAutoApproval(List.of(labels, passing, images)).violations(INPUT);

    assertThat(violations).containsExactly("LABEL_MISSING:ingredients", "MISSING_IMAGE");
  }

  @Test
  void prohibitedWordRuleBlocksAutoApprovalWhenWired() {
    ProductAutoApproval approval = new ProductAutoApproval(List.of(new ProhibitedWordRule()));

    assertThat(approval.violations(new ProductCheckInput("Miracle cure serum", "", "", 0L, 0L)))
        .containsExactly("PROHIBITED_WORD:miracle cure");
    assertThat(approval.violations(INPUT)).isEmpty();
  }

  private static ProductValidationRule passing() {
    return input -> Optional.empty();
  }
}
