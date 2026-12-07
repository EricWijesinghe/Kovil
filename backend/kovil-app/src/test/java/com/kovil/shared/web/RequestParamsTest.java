package com.kovil.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.error.ProblemException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class RequestParamsTest {

  private static final UUID ID = UUID.fromString("0190f0a2-7c11-7000-8000-000000000001");

  @Test
  void blankToNullKeepsValuesAndDropsBlanks() {
    assertThat(RequestParams.blankToNull(null)).isNull();
    assertThat(RequestParams.blankToNull("   ")).isNull();
    assertThat(RequestParams.blankToNull("q")).isEqualTo("q");
  }

  @Test
  void longCursorParsesNumberAndTreatsBlankAsFirstPage() {
    assertThat(RequestParams.longCursor("42")).isEqualTo(42L);
    assertThat(RequestParams.longCursor(null)).isNull();
    assertThat(RequestParams.longCursor(" ")).isNull();
  }

  @Test
  void longCursorRejectsNonNumericAsBadRequest() {
    assertThatThrownBy(() -> RequestParams.longCursor("abc"))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> {
              assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
              assertThat(e.getBody().getDetail()).isEqualTo("invalid cursor");
              assertThat(e.getBody().getProperties())
                  .containsEntry("code", ErrorCode.VALIDATION_FAILED);
            });
  }

  @Test
  void uuidCursorParsesIdAndTreatsBlankAsFirstPage() {
    assertThat(RequestParams.uuidCursor(ID.toString())).isEqualTo(ID);
    assertThat(RequestParams.uuidCursor(null)).isNull();
    assertThat(RequestParams.uuidCursor("")).isNull();
  }

  @Test
  void uuidCursorRejectsMalformedIdAsBadRequest() {
    assertThatThrownBy(() -> RequestParams.uuidCursor("not-a-uuid"))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> {
              assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
              assertThat(e.getBody().getProperties())
                  .containsEntry("code", ErrorCode.VALIDATION_FAILED);
            });
  }

  @Test
  void requiredReturnsValueOrRaisesProblemWithGivenMessage() {
    assertThat(RequestParams.required("v", "missing")).isEqualTo("v");

    assertThatThrownBy(() -> RequestParams.required(null, "amount is required"))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> {
              assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
              assertThat(e.getBody().getDetail()).isEqualTo("amount is required");
            });
  }
}
