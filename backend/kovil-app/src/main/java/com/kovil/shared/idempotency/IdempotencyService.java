package com.kovil.shared.idempotency;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Runs a money POST at most once per (principal, key). Holds no transaction: the action may call
 * external services. A failed action frees its claim so the same key can be retried.
 */
@Service
public class IdempotencyService {

  private static final HttpStatus UNPROCESSABLE = HttpStatus.valueOf(422);
  private static final String ALGORITHM = "SHA-256";
  private static final int MAX_KEY_LENGTH = 255;

  private final IdempotencyRepository repository;

  IdempotencyService(IdempotencyRepository repository) {
    this.repository = repository;
  }

  public IdempotencyOutcome run(
      long principalId, String key, String requestBody, Supplier<StoredResponse> action) {
    if (key == null || key.isBlank() || key.length() > MAX_KEY_LENGTH) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          ErrorCode.VALIDATION_FAILED,
          "Idempotency-Key header required (1-255 characters)");
    }
    String hash = sha256Hex(requestBody);
    if (repository.tryStart(principalId, key, hash)) {
      return execute(principalId, key, action);
    }
    IdempotencyRepository.Row row =
        repository
            .find(principalId, key)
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
    repository.complete(principalId, key, response);
    return new IdempotencyOutcome(response, false);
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
