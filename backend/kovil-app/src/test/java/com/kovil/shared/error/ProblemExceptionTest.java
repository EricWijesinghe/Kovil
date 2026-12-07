package com.kovil.shared.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

class ProblemExceptionTest {

  @Test
  void constructorBuildsRfc9457ProblemWithStableCode() {
    ProblemException ex =
        new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "bad input");

    ProblemDetail body = ex.getBody();
    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(body.getStatus()).isEqualTo(400);
    assertThat(body.getTitle()).isEqualTo("Bad Request");
    assertThat(body.getDetail()).isEqualTo("bad input");
    assertThat(body.getProperties()).containsEntry("code", "VALIDATION_FAILED");
  }

  @Test
  void forbiddenIs403WithAuthForbiddenCode() {
    ProblemException ex = ProblemException.forbidden("no access");

    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    assertThat(ex.getBody().getTitle()).isEqualTo("Forbidden");
    assertThat(ex.getBody().getDetail()).isEqualTo("no access");
    assertThat(ex.getBody().getProperties()).containsEntry("code", ProblemException.AUTH_FORBIDDEN);
  }

  @Test
  void notFoundIs404WithNotFoundCode() {
    ProblemException ex = ProblemException.notFound("missing order");

    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(ex.getBody().getTitle()).isEqualTo("Not Found");
    assertThat(ex.getBody().getDetail()).isEqualTo("missing order");
    assertThat(ex.getBody().getProperties()).containsEntry("code", ProblemException.NOT_FOUND);
  }

  @Test
  void conflictIs409AndCarriesTheCallersCode() {
    ProblemException ex =
        ProblemException.conflict(ProblemException.COOLDOWN_ACTIVE, "try again later");

    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(ex.getBody().getTitle()).isEqualTo("Conflict");
    assertThat(ex.getBody().getProperties())
        .containsEntry("code", ProblemException.COOLDOWN_ACTIVE);
  }
}
