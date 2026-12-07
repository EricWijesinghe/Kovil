package com.kovil.shared.web;

import com.kovil.shared.error.ProblemException;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/**
 * Request-parameter helpers shared by controllers; kept out of controllers so they carry no
 * endpoints.
 */
public final class RequestParams {

  private RequestParams() {}

  public static String blankToNull(String s) {
    return s == null || s.isBlank() ? null : s;
  }

  public static Long longCursor(String cursor) {
    if (cursor == null || cursor.isBlank()) {
      return null;
    }
    try {
      return Long.parseLong(cursor);
    } catch (NumberFormatException e) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "invalid cursor");
    }
  }

  public static UUID uuidCursor(String cursor) {
    if (cursor == null || cursor.isBlank()) {
      return null;
    }
    try {
      return UUID.fromString(cursor);
    } catch (IllegalArgumentException e) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "invalid cursor");
    }
  }

  public static <T> T required(T value, String message) {
    if (value == null) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message);
    }
    return value;
  }
}
