package com.kovil.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.HashMap;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.MapBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;

class ApiExceptionHandlerValidationTest {

  private final ApiExceptionHandler handler = new ApiExceptionHandler();

  @Test
  void firstFieldErrorBecomesDetailWithBadRequest() {
    MapBindingResult binding = new MapBindingResult(new HashMap<>(), "request");
    binding.addError(new FieldError("request", "amount", "must be positive"));
    binding.addError(new FieldError("request", "sku", "must not be blank"));

    ResponseEntity<ProblemDetail> response =
        handler.handleValidation(
            new MethodArgumentNotValidException(mock(MethodParameter.class), binding));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody().getDetail()).isEqualTo("amount must be positive");
    assertThat(response.getBody().getProperties())
        .containsEntry("code", ErrorCode.VALIDATION_FAILED);
  }

  @Test
  void validationWithoutFieldErrorsFallsBackToGenericDetail() {
    MapBindingResult binding = new MapBindingResult(new HashMap<>(), "request");

    ResponseEntity<ProblemDetail> response =
        handler.handleValidation(
            new MethodArgumentNotValidException(mock(MethodParameter.class), binding));

    assertThat(response.getBody().getDetail()).isEqualTo("Request validation failed");
    assertThat(response.getBody().getStatus()).isEqualTo(400);
  }

  @Test
  void problemShapeUsesAboutBlankTypeTitleAndCode() {
    ProblemDetail pd = ApiExceptionHandler.problem(HttpStatus.CONFLICT, "EMAIL_TAKEN", "taken");

    assertThat(pd.getType().toString()).isEqualTo("about:blank");
    assertThat(pd.getStatus()).isEqualTo(409);
    assertThat(pd.getTitle()).isEqualTo("Conflict");
    assertThat(pd.getDetail()).isEqualTo("taken");
    assertThat(pd.getProperties()).containsEntry("code", "EMAIL_TAKEN");
  }
}
