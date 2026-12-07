package com.kovil.media.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Request and response bodies for the media endpoints. */
public final class MediaDtos {

  public static final int MAX_BYTES = 20 * 1024 * 1024;

  private MediaDtos() {}

  public record UploadRequest(
      @NotNull MediaPurpose purpose,
      @NotBlank String contentType,
      @Min(1) @Max(MAX_BYTES) int contentLength) {}

  /** Client PUTs the bytes to {@code uploadUrl} with exactly these headers, then completes. */
  public record UploadTicket(
      UUID id, String uploadUrl, String method, Map<String, String> headers, Instant expiresAt) {}

  /**
   * Status view. {@code urls} carries public CDN URLs for public purposes, or short-lived signed
   * GET URLs (with {@code urlsExpireAt}) for private purposes. Empty until READY.
   */
  public record MediaAssetView(
      UUID id,
      MediaPurpose purpose,
      String status,
      String moderationStatus,
      Map<String, String> urls,
      Instant urlsExpireAt) {}
}
