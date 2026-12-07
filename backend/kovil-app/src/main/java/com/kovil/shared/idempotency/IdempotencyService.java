package com.kovil.shared.idempotency;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Runs a money POST at most once per (principal, key). Holds no transaction: the action may call
 * external services. A failed action frees its claim so the same key can be retried.
 */
@Service
public class IdempotencyService {

  private static final Logger LOG = LoggerFactory.getLogger(IdempotencyService.class);
  private static final HttpStatus UNPROCESSABLE = HttpStatus.valueOf(422);
  private static final String ALGORITHM = "SHA-256";
  private static final int MAX_KEY_LENGTH = 255;

  /** Absorbs a transient DB blip. Bounded so a dead DB cannot hold the request open. */
  private static final int COMPLETE_ATTEMPTS = 3;

  private final IdempotencyRepository repository;

  IdempotencyService(IdempotencyRepository repository) {
    this.repository = repository;
  }

  /**
   * Runs {@code action} at most once per (principal, endpoint, key). The endpoint is hashed into
   * the stored key, so one client key reused on another route is a new request.
   */
  public IdempotencyOutcome run(
      long principalId,
      String endpoint,
      String key,
      String requestBody,
      Supplier<StoredResponse> action) {
    if (key == null || key.isBlank() || key.length() > MAX_KEY_LENGTH) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          ErrorCode.VALIDATION_FAILED,
          "Idempotency-Key header required (1-255 characters)");
    }
    String hash = sha256Hex(requestBody);
    String scoped = scopedKey(endpoint, key);
    if (repository.tryStart(principalId, scoped, hash)) {
      return execute(principalId, scoped, action);
    }
    IdempotencyRepository.Row row =
        repository
            .find(principalId, scoped)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT, ErrorCode.IDEMPOTENCY_IN_PROGRESS, "retry"));
    return existing(row, hash);
  }

  private IdempotencyOutcome execute(
      long principalId, String key, Supplier<StoredResponse> action) {
    StoredResponse response;
    try {
      response = action.get();
    } catch (RuntimeException e) {
      repository.release(principalId, key);
      throw e;
    }
    completeWithRetry(principalId, key, response);
    return new IdempotencyOutcome(response, false);
  }

  /**
   * The action has already moved money, so the claim is never released here (a retry would repeat
   * it). If every attempt fails the claim stays IN_PROGRESS until it expires, a same-key retry gets
   * 409 rather than a second execution, and the real result still goes back to the caller. Ops
   * reconciles from the ERROR log line.
   */
  private void completeWithRetry(long principalId, String key, StoredResponse response) {
    RuntimeException last = null;
    for (int attempt = 1; attempt <= COMPLETE_ATTEMPTS; attempt++) {
      try {
        repository.complete(principalId, key, response);
        return;
      } catch (RuntimeException e) {
        last = e;
      }
    }
    LOG.error(
        "idempotency complete failed after action principal={} status={}",
        principalId,
        response.status(),
        last);
  }

  private static IdempotencyOutcome existing(IdempotencyRepository.Row row, String hash) {
    if (!row.requestHash().equals(hash)) {
      throw new ApiException(
          UNPROCESSABLE,
          ErrorCode.IDEMPOTENCY_KEY_REUSED,
          "Idempotency-Key was used with a different request body");
    }
    if (!"DONE".equals(row.status())) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.IDEMPOTENCY_IN_PROGRESS, "Request is still in progress");
    }
    return new IdempotencyOutcome(
        new StoredResponse(row.responseStatus(), row.responseBody()), true);
  }

  /** Fixed-width stored key (the column is capped at 255 characters). */
  static String scopedKey(String endpoint, String key) {
    return sha256Hex(endpoint + "\n" + key);
  }

  static String sha256Hex(String body) {
    try {
      byte[] digest =
          MessageDigest.getInstance(ALGORITHM).digest(body.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(ALGORITHM + " unavailable", e);
    }
  }
}
