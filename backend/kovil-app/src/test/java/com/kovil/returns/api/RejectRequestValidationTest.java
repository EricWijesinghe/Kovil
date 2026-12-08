package com.kovil.returns.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.returns.api.ReturnDtos.RejectRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

/**
 * Server-side guard for the seller reject reason: the controller's @Valid relies on these
 * constraints.
 */
class RejectRequestValidationTest {

  private static final Validator VALIDATOR;

  static {
    try (var factory = Validation.buildDefaultValidatorFactory()) {
      VALIDATOR = factory.getValidator();
    }
  }

  @Test
  void nullOrBlankReasonIsRejected() {
    assertThat(VALIDATOR.validate(new RejectRequest(null))).hasSize(1);
    assertThat(VALIDATOR.validate(new RejectRequest(""))).hasSize(1);
    assertThat(VALIDATOR.validate(new RejectRequest("   "))).hasSize(1);
  }

  @Test
  void reasonUpToFiveHundredCharsIsAccepted() {
    assertThat(VALIDATOR.validate(new RejectRequest("Item was used"))).isEmpty();
    assertThat(VALIDATOR.validate(new RejectRequest("a".repeat(500)))).isEmpty();
  }

  @Test
  void reasonOverFiveHundredCharsIsRejected() {
    assertThat(VALIDATOR.validate(new RejectRequest("a".repeat(501)))).hasSize(1);
  }
}
