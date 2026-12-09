package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductCheckInput;
import com.kovil.catalog.api.ProductValidationRule;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Rejects a registration with no option (variant). Reports {@code MISSING_VARIANT}. */
@Component
class VariantRequiredRule implements ProductValidationRule {

  static final String CODE = "MISSING_VARIANT";

  private final ProductRepository products;

  VariantRequiredRule(ProductRepository products) {
    this.products = products;
  }

  @Override
  public Optional<String> violation(ProductCheckInput input) {
    return products.variants(input.productId()).isEmpty() ? Optional.of(CODE) : Optional.empty();
  }
}
