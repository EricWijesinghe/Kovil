package com.kovil.review.internal;

import com.kovil.media.api.MediaView;
import com.kovil.review.api.ReviewDtos.ReviewPhoto;
import com.kovil.review.api.ReviewDtos.ReviewRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * review_media.storage_key holds either a legacy object key (reviews/{userId}/...) or the id of a
 * media-module upload. An id is stored as its canonical UUID text, which never contains a slash, so
 * the two never collide.
 */
final class ReviewMedia {

  private ReviewMedia() {}

  /** Stored values in display order: legacy keys first, then media ids. */
  static List<String> stored(ReviewRequest request) {
    List<String> out = new ArrayList<>(request.mediaKeys());
    request.mediaIds().forEach(id -> out.add(id.toString()));
    return out;
  }

  static Optional<UUID> mediaId(String stored) {
    if (stored.contains("/")) {
      return Optional.empty();
    }
    try {
      UUID id = UUID.fromString(stored);
      return id.toString().equals(stored) ? Optional.of(id) : Optional.empty();
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  static boolean isLegacyKey(String stored) {
    return mediaId(stored).isEmpty();
  }

  /** Photos for the stored ids that the media module serves; unready or unknown ids drop out. */
  static List<ReviewPhoto> photos(List<String> stored, Map<UUID, MediaView> views) {
    return stored.stream()
        .map(ReviewMedia::mediaId)
        .flatMap(Optional::stream)
        .map(views::get)
        .filter(v -> v != null)
        .map(v -> new ReviewPhoto(v.id(), v.thumbnailUrl(), v.mediumUrl(), v.largeUrl()))
        .toList();
  }
}
