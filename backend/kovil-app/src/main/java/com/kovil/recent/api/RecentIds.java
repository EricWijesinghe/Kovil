package com.kovil.recent.api;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/** Parses the guest id list. Kept out of the controller so it is not an endpoint method. */
final class RecentIds {

  static final int MAX_GUEST_IDS = 100;

  private RecentIds() {}

  /** Comma-separated public ids; duplicates collapse, the cap and format are validated here. */
  static List<UUID> parse(String raw) {
    if (raw == null || raw.isBlank()) {
      return List.of();
    }
    List<String> parts =
        Arrays.stream(raw.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .distinct()
            .toList();
    if (parts.size() > MAX_GUEST_IDS) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "At most " + MAX_GUEST_IDS + " ids");
    }
    try {
      return parts.stream().map(UUID::fromString).toList();
    } catch (IllegalArgumentException e) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "ids must be UUIDs");
    }
  }
}
