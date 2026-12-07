package com.kovil.qna.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Q&A failures as shared ApiException (rendered as RFC 9457 by the shared handler). */
final class QnaErrors {

  private QnaErrors() {}

  /** Same answer for "missing", "hidden" and "not yours", so ids cannot be probed. */
  static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Question not found");
  }

  static ApiException productNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Product not found");
  }
}
