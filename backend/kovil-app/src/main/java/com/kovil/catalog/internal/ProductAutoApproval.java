package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductCheckInput;
import com.kovil.catalog.api.ProductValidationRule;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Runs every registered {@link ProductValidationRule} on seller submit. A product that passes all
 * rules goes live at once; a failing one is refused with its violation code and stays a draft.
 */
@Component
class ProductAutoApproval {

  private final List<ProductValidationRule> rules;

  ProductAutoApproval(List<ProductValidationRule> rules) {
    this.rules = List.copyOf(rules);
  }

  /** Every failing rule's code, in rule order (S-13 lists all reasons). Empty when all pass. */
  List<String> violations(ProductCheckInput input) {
    return rules.stream().map(rule -> rule.violation(input)).flatMap(Optional::stream).toList();
  }
}
