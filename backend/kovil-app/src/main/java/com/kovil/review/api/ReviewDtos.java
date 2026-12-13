package com.kovil.review.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Request and response shapes for the review endpoints. No reviewer identity is exposed. */
public final class ReviewDtos {

  private ReviewDtos() {}

  public enum FitFeedback {
    SMALL,
    TRUE_TO_SIZE,
    LARGE
  }

  public enum ReviewStatus {
    PUBLISHED,
    HIDDEN
  }

  public enum ReportReason {
    SPAM,
    ABUSE,
    FAKE,
    PERSONAL_INFO,
    OTHER,
    NOT_OWN_PHOTO
  }

  public enum ReportStatus {
    OPEN,
    UPHELD,
    DISMISSED
  }

  public enum ReportAction {
    UPHOLD,
    DISMISS
  }

  /** Create and full-replace update share one shape. Body metrics need bodyOptIn = true. */
  public record ReviewRequest(
      @NotNull @Min(1) @Max(5) Integer rating,
      FitFeedback fit,
      @Min(100) @Max(250) Integer heightCm,
      @Min(25) @Max(300) Integer weightKg,
      boolean bodyOptIn,
      @Size(max = 100) String title,
      @Size(max = 2000) String body,
      @Size(max = 5) List<@NotBlank @Size(max = 300) String> mediaKeys,
      /** Reviewer's usual size for the product's category, snapshot from the fit profile. */
      @Size(max = 20) String usualSize,
      /** READY REVIEW-purpose uploads of the caller (POST /v1/media/uploads), in display order. */
      @Size(max = 5) List<@NotNull UUID> mediaIds) {

    public ReviewRequest {
      mediaKeys = mediaKeys == null ? List.of() : List.copyOf(mediaKeys);
      mediaIds = mediaIds == null ? List.of() : List.copyOf(mediaIds);
      // Usual size is body info like height and weight: kept only with the opt-in.
      usualSize = bodyOptIn && usualSize != null && !usualSize.isBlank() ? usualSize.strip() : null;
    }

    /** Request without media-module photos (legacy keys only). */
    public ReviewRequest(
        Integer rating,
        FitFeedback fit,
        Integer heightCm,
        Integer weightKg,
        boolean bodyOptIn,
        String title,
        String body,
        List<String> mediaKeys,
        String usualSize) {
      this(rating, fit, heightCm, weightKg, bodyOptIn, title, body, mediaKeys, usualSize, null);
    }

    /** True when the review carries at least one photo, legacy key or media upload. */
    public boolean hasPhoto() {
      return !mediaKeys.isEmpty() || !mediaIds.isEmpty();
    }
  }

  public record ReviewView(
      UUID id,
      UUID productId,
      int rating,
      FitFeedback fit,
      Integer heightCm,
      Integer weightKg,
      String title,
      String body,
      List<String> mediaKeys,
      ReviewStatus status,
      int helpfulCount,
      String sellerReply,
      Instant sellerReplyAt,
      Instant createdAt,
      Instant updatedAt,
      String usualSize,
      boolean pointsRewarded,
      /** Photos uploaded through the media module, CDN URLs. Legacy photos stay in mediaKeys. */
      List<ReviewPhoto> photos) {}

  public record ReviewPhoto(UUID id, String thumbnailUrl, String mediumUrl, String largeUrl) {}

  public record FitDistribution(long small, long trueToSize, long large) {}

  /** averageRating is null when the product has no published reviews. */
  public record ReviewSummary(BigDecimal averageRating, long count, FitDistribution fit) {}

  public record SellerReplyRequest(@NotBlank @Size(max = 1000) String body) {}

  public record ReportRequest(@NotNull ReportReason reason, @Size(max = 500) String detail) {}

  public record ModerationRequest(@NotNull ReviewStatus status, @Size(max = 500) String reason) {}

  public record ResolveReportRequest(@NotNull ReportAction action) {}

  public record AppealRequest(@NotBlank @Size(max = 1000) String body) {}

  public record AppealView(String body, Instant createdAt) {}

  /** appeal is null until the author appeals. Decisions apply to the review, not one report. */
  public record ReportView(
      UUID id,
      ReviewView review,
      ReportReason reason,
      String detail,
      ReportStatus status,
      Instant createdAt,
      AppealView appeal) {}
}
