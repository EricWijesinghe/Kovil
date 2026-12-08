package com.kovil.community.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorCodec;
import com.kovil.shared.web.ErrorCode;
import com.kovil.shared.web.RequestParams;
import org.springframework.http.HttpStatus;

/** Community failures. Hidden and missing posts answer the same way, so ids cannot be probed. */
final class CommunityErrors {

  private CommunityErrors() {}

  static ApiException postNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Post not found");
  }

  static ApiException commentNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Comment not found");
  }

  static ApiException notAuthor() {
    return new ApiException(HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "Not the author");
  }

  static ApiException restricted() {
    return new ApiException(
        HttpStatus.FORBIDDEN, "COMMUNITY_RESTRICTED", "Posting is restricted for this account");
  }

  static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, detail);
  }

  /** Keyset position from an opaque cursor, or {@code fallback} when the cursor is absent. */
  static long afterId(String cursor, long fallback) {
    Long decoded = RequestParams.longCursor(CursorCodec.decode(cursor));
    return decoded == null ? fallback : decoded;
  }
}
