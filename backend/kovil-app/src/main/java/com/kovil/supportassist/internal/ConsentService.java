package com.kovil.supportassist.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.supportassist.api.SupportAssistDtos.ConsentStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Records the customer's acceptance of the AI disclosure (ADR-037). Required before first use. */
@Service
public class ConsentService {

  /**
   * Disclosure version. Bump when the disclosure text changes; old consent then no longer counts.
   */
  public static final String CURRENT_VERSION = "support-ai-1";

  private final ConsentRepository repository;

  public ConsentService(ConsentRepository repository) {
    this.repository = repository;
  }

  public ConsentStatus status(long userId) {
    return new ConsentStatus(repository.exists(userId, CURRENT_VERSION), CURRENT_VERSION);
  }

  public ConsentStatus accept(long userId, String version) {
    if (!CURRENT_VERSION.equals(version)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Consent version is not current");
    }
    repository.insert(userId, version);
    return status(userId);
  }

  public void requireConsent(long userId) {
    if (!repository.exists(userId, CURRENT_VERSION)) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "Consent required before first use");
    }
  }
}
