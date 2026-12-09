package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductCheckInput;
import com.kovil.catalog.api.ProductValidationRule;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Rejects a registration missing a required category label (S-12: cosmetics full ingredients,
 * expiry, manufacturer, responsible seller, volume). Reports {@code LABEL_MISSING:<attr_key>}.
 */
@Component
class RequiredLabelRule implements ProductValidationRule {

  static final String CODE = "LABEL_MISSING";

  private final NewcomerRepository repo;

  RequiredLabelRule(NewcomerRepository repo) {
    this.repo = repo;
  }

  @Override
  public Optional<String> violation(ProductCheckInput input) {
    return repo.schemaFor(input.categoryId()).stream()
        .filter(spec -> spec.required())
        .filter(spec -> !repo.hasAttribute(input.productId(), spec.key()))
        .findFirst()
        .map(spec -> CODE + ":" + spec.key());
  }
}
