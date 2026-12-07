package com.kovil.ads.api;

import com.kovil.ads.AdPlacement;
import com.kovil.shared.error.ProblemException;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/**
 * Boundary parsing for anonymous ad requests; kept off the controller so it carries no endpoints.
 */
final class AdRequestParams {

  private AdRequestParams() {}

  static AdPlacement parsePlacement(String raw) {
    try {
      return AdPlacement.valueOf(raw);
    } catch (IllegalArgumentException e) {
      throw badRequest("unknown placement");
    }
  }

  /** Anonymous id is a client-generated UUID. Anything else is rejected at the boundary. */
  static String requireAnonId(String raw) {
    try {
      return UUID.fromString(raw).toString();
    } catch (IllegalArgumentException e) {
      throw badRequest("anonId must be a UUID");
    }
  }

  static ProblemException badRequest(String detail) {
    return new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", detail);
  }
}
