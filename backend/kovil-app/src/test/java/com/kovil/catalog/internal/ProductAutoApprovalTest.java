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
    assertThat(new ProductAutoApproval(List.of()).firstViolation(INPUT)).isEmpty();
  }

  @Test
  void allRulesPassingMeansAutoApproved() {
    ProductAutoApproval approval = new ProductAutoApproval(List.of(passing(), passing()));

    assertThat(approval.firstViolation(INPUT)).isEmpty();
  }

  @Test
  void firstViolationWinsAndLaterRulesAreSkipped() {
    ProductValidationRule failing = input -> Optional.of("LABEL_MISSING");
    boolean[] laterRan = {false};
    ProductValidationRule later =
        input -> {
          laterRan[0] = true;
          return Optional.empty();
        };

    Optional<String> violation =
        new ProductAutoApproval(List.of(failing, later)).firstViolation(INPUT);

    assertThat(violation).contains("LABEL_MISSING");
    assertThat(laterRan[0]).isFalse();
  }

  @Test
  void prohibitedWordRuleBlocksAutoApprovalWhenWired() {
    ProductAutoApproval approval = new ProductAutoApproval(List.of(new ProhibitedWordRule()));

    assertThat(approval.firstViolation(new ProductCheckInput("Miracle cure serum", "", "", 0L, 0L)))
        .contains(ProhibitedWordRule.CODE);
    assertThat(approval.firstViolation(INPUT)).isEmpty();
  }

  private static ProductValidationRule passing() {
    return input -> Optional.empty();
  }
}
