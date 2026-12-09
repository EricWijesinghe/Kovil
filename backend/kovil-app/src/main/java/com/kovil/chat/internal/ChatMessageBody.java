package com.kovil.chat.internal;

import static com.kovil.chat.api.ChatDtos.MAX_BODY_LENGTH;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Message text rules: trimmed, at most MAX_BODY_LENGTH chars, non-blank unless it has photos. */
final class ChatMessageBody {

  private ChatMessageBody() {}

  /** A photo-only message (C-33) may have an empty body; text-only messages may not. */
  static String normalize(String raw, boolean hasPhotos) {
    String body = raw == null ? "" : raw.strip();
    if (body.isEmpty() && !hasPhotos) {
      throw invalid("Message is empty");
    }
    if (body.length() > MAX_BODY_LENGTH) {
      throw invalid("Message is too long");
    }
    return body;
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }
}
