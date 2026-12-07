package com.kovil.shared.web;

import org.springframework.http.HttpStatus;

/**
 * Expected business failure. Rendered as application/problem+json by {@link ApiExceptionHandler}.
 */
public class ApiException extends RuntimeException {

  private final transient HttpStatus status;
  private final String code;

  public ApiException(HttpStatus status, String code, String detail) {
    super(detail);
    this.status = status;
    this.code = code;
  }

  public HttpStatus status() {
    return status;
  }

  public String code() {
    return code;
  }
}
