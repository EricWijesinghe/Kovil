package com.kovil.ads.launch.api;

import com.kovil.shared.error.ProblemException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

/**
 * Request validators for the launch-ad endpoints; kept out of the controller so its methods stay
 * annotated.
 */
final class LaunchAdInputs {
  private LaunchAdInputs() {}

  private static final Pattern LOCALE = Pattern.compile("^[a-z]{2}(-[A-Za-z]{2,4})?$");
  private static final Pattern VERSION = Pattern.compile("^[0-9]{1,6}(\\.[0-9]{1,6}){0,3}$");
  private static final Set<String> PLATFORMS = Set.of("IOS", "ANDROID", "WEB");

  static String requireLocale(String raw) {
    if (!LOCALE.matcher(raw).matches()) {
      throw badRequest("invalid locale");
    }
    return raw;
  }

  static String requirePlatform(String raw) {
    if (!PLATFORMS.contains(raw)) {
      throw badRequest("unknown platform");
    }
    return raw;
  }

  static String requireVersion(String raw) {
    if (raw != null && !VERSION.matcher(raw).matches()) {
      throw badRequest("invalid appVersion");
    }
    return raw;
  }

  static Instant parseInstant(String raw) {
    try {
      return Instant.parse(raw);
    } catch (DateTimeParseException e) {
      throw badRequest("installedAt must be ISO-8601");
    }
  }

  static String requireUuid(String raw) {
    try {
      return UUID.fromString(raw).toString();
    } catch (IllegalArgumentException e) {
      throw badRequest("deviceId must be a UUID");
    }
  }

  static ProblemException badRequest(String detail) {
    return new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", detail);
  }
}
