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

  /** Empty when every rule passes; otherwise the first violation code. */
  Optional<String> firstViolation(ProductCheckInput input) {
    for (ProductValidationRule rule : rules) {
      Optional<String> violation = rule.violation(input);
      if (violation.isPresent()) {
        return violation;
      }
    }
    return Optional.empty();
  }
}
