package com.kovil.likes.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorCodec;
import com.kovil.shared.web.ErrorCode;
import com.kovil.shared.web.RequestParams;
import org.springframework.http.HttpStatus;

/**
 * Likes-module failures. Missing and not-visible targets answer the same way, so ids cannot be
 * probed.
 */
final class LikesErrors {

  private LikesErrors() {}

  static ApiException productNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Product not found");
  }

  static ApiException shopNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Shop not found");
  }

  static ApiException ownShop() {
    return new ApiException(
        HttpStatus.UNPROCESSABLE_CONTENT,
        ErrorCode.VALIDATION_FAILED,
        "Cannot follow your own shop");
  }

  /** Cursors are keyset ids. A missing cursor starts from the newest row. */
  static long afterId(String cursor) {
    Long decoded = RequestParams.longCursor(CursorCodec.decode(cursor));
    return decoded == null ? Long.MAX_VALUE : decoded;
  }
}
