package com.kovil.shared.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** RFC 9457 problem with a stable {@code code} property (openapi ErrorCode). */
public class ProblemException extends ErrorResponseException {

  private static final long serialVersionUID = 1L;

  public static final String AUTH_FORBIDDEN = "AUTH_FORBIDDEN";
  public static final String NOT_FOUND = "NOT_FOUND";
  public static final String COOLDOWN_ACTIVE = "COOLDOWN_ACTIVE";
  public static final String ILLEGAL_TRANSITION = "ILLEGAL_TRANSITION";
  public static final String STEP_UP_REQUIRED = "STEP_UP_REQUIRED";

  public ProblemException(HttpStatus status, String code, String detail) {
    super(status, problem(status, code, detail), null);
  }

  private static ProblemDetail problem(HttpStatus status, String code, String detail) {
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
    pd.setTitle(status.getReasonPhrase());
    pd.setProperty("code", code);
    return pd;
  }

  public static ProblemException forbidden(String detail) {
    return new ProblemException(HttpStatus.FORBIDDEN, AUTH_FORBIDDEN, detail);
  }

  public static ProblemException notFound(String detail) {
    return new ProblemException(HttpStatus.NOT_FOUND, NOT_FOUND, detail);
  }

  public static ProblemException conflict(String code, String detail) {
    return new ProblemException(HttpStatus.CONFLICT, code, detail);
  }
}
