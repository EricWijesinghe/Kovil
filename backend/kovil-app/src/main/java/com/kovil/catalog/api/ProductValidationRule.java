package com.kovil.catalog.api;

import java.util.Optional;

/**
 * Validation pipeline hook for automatic registration checks. Every Spring bean of this type runs on
 * seller submit (see ProductAutoApproval); a product is auto-approved only when all rules pass.
 * The cosmetics label check plugs in here: add a @Component implementing this interface, do not edit
 * the pipeline.
 */
public interface ProductValidationRule {

  /** Empty when the registration passes; otherwise a short code for staff logs. */
  Optional<String> violation(ProductCheckInput input);
}
