package com.kovil.media.internal;

import com.kovil.media.api.StorageHealth;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.model.S3Exception;

/**
 * One HEAD on a fixed key with the task role. Found or 404 both prove the bucket answers; 401/403
 * means the role or bucket is wrong.
 */
@Component
class StorageProbe implements StorageHealth {

  static final String PROBE_KEY = "health/connection-test";
  private static final int HTTP_UNAUTHORIZED = 401;
  private static final int HTTP_FORBIDDEN = 403;

  private final ObjectStorage storage;

  StorageProbe(ObjectStorage storage) {
    this.storage = storage;
  }

  @Override
  public boolean configured() {
    return storage.enabled();
  }

  @Override
  public Result check() {
    if (!configured()) {
      return Result.NOT_CONFIGURED;
    }
    try {
      storage.head(PROBE_KEY);
      return Result.OK;
    } catch (S3Exception e) {
      int status = e.statusCode();
      return status == HTTP_UNAUTHORIZED || status == HTTP_FORBIDDEN
          ? Result.REJECTED
          : Result.UNREACHABLE;
    } catch (SdkException e) {
      return Result.UNREACHABLE;
    }
  }
}
