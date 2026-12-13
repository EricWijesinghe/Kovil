package com.kovil.media.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Duration;
import java.util.Optional;
import org.springframework.http.HttpStatus;

/** Fail-closed default when kovil.media.provider is none: every storage call is refused. */
final class UnconfiguredStorage implements ObjectStorage {

  @Override
  public boolean enabled() {
    return false;
  }

  @Override
  public String presignPut(String key, String contentType, long contentLength, Duration ttl) {
    throw unavailable();
  }

  @Override
  public String presignGet(String key, Duration ttl) {
    throw unavailable();
  }

  @Override
  public String presignGetNoStore(String key, Duration ttl) {
    throw unavailable();
  }

  @Override
  public Optional<StoredObject> head(String key) {
    throw unavailable();
  }

  @Override
  public byte[] read(String key) {
    throw unavailable();
  }

  @Override
  public void write(String key, byte[] bytes, String contentType) {
    throw unavailable();
  }

  @Override
  public void delete(String key) {
    throw unavailable();
  }

  private static ApiException unavailable() {
    return new ApiException(
        HttpStatus.SERVICE_UNAVAILABLE,
        ErrorCode.SERVICE_UNAVAILABLE,
        "media storage not configured");
  }
}
