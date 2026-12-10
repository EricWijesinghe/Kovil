package com.kovil.user.api;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;

/** Declared nationality: an ISO 3166-1 alpha-2 code, or null when the member has not chosen one. */
public final class Nationality {

  private static final Set<String> CODES = Set.of(Locale.getISOCountries());

  private Nationality() {}

  /** Blank means unset. Anything else must be a known alpha-2 code (case-insensitive). */
  public static String normalize(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    String code = raw.trim().toUpperCase(Locale.ROOT);
    if (!CODES.contains(code)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "unknown nationality code");
    }
    return code;
  }
}
