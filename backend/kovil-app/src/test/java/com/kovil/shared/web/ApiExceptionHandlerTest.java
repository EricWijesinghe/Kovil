package com.kovil.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.shared.ratelimit.RateLimitExceededException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

class ApiExceptionHandlerTest {

  private final ApiExceptionHandler handler = new ApiExceptionHandler();

  @Test
  void apiExceptionKeepsStatusAndCode() {
    ResponseEntity<ProblemDetail> response =
        handler.handleApi(new ApiException(HttpStatus.CONFLICT, ErrorCode.EMAIL_TAKEN, "taken"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody().getProperties()).containsEntry("code", ErrorCode.EMAIL_TAKEN);
    assertThat(response.getBody().getDetail()).isEqualTo("taken");
  }

  @Test
  void rateLimitAddsRetryAfter() {
    ResponseEntity<ProblemDetail> response =
        handler.handleRateLimit(new RateLimitExceededException("auth.signIn", 42));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("42");
    assertThat(response.getBody().getProperties()).containsEntry("code", ErrorCode.RATE_LIMITED);
  }

  @Test
  void unreadableBodyIsValidationFailure() {
    ResponseEntity<ProblemDetail> response =
        handler.handleUnreadable(
            new HttpMessageNotReadableException("bad json", (HttpInputMessage) null));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody().getProperties())
        .containsEntry("code", ErrorCode.VALIDATION_FAILED);
  }
}
