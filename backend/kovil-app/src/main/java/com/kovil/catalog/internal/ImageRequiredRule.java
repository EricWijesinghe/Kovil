package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductCheckInput;
import com.kovil.catalog.api.ProductValidationRule;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Rejects a registration with no representative image (s-reg-done). Reports {@code MISSING_IMAGE}.
 */
@Component
class ImageRequiredRule implements ProductValidationRule {

  static final String CODE = "MISSING_IMAGE";

  private final ProductRepository products;

  ImageRequiredRule(ProductRepository products) {
    this.products = products;
  }

  @Override
  public Optional<String> violation(ProductCheckInput input) {
    return products.images(input.productId()).isEmpty() ? Optional.of(CODE) : Optional.empty();
  }
}
