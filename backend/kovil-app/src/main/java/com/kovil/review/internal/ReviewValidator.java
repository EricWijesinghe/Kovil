package com.kovil.review.internal;

import com.kovil.review.api.ReviewDtos.ReviewRequest;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;

/** Rules a request cannot express as annotations: opt-in body metrics and photo ownership. */
final class ReviewValidator {

  static final int MAX_MEDIA = 5;
  private static final Pattern MEDIA_NAME =
      Pattern.compile("[A-Za-z0-9_-]{8,64}\\.(?:jpg|jpeg|png|webp)");

  private ReviewValidator() {}

  static void check(ReviewRequest request, long userId) {
    if (request.mediaKeys().size() + request.mediaIds().size() > MAX_MEDIA) {
      throw ReviewErrors.invalid("At most " + MAX_MEDIA + " photos per review");
    }
    boolean hasMetrics = request.heightCm() != null || request.weightKg() != null;
    if (hasMetrics && !request.bodyOptIn()) {
      throw ReviewErrors.invalid("Height and weight need bodyOptIn");
    }
    checkMedia(request.mediaKeys(), userId);
  }

  /** Keys must sit under the caller's own prefix, so no one attaches another user's upload. */
  static void checkMedia(List<String> keys, long userId) {
    if (keys.size() > MAX_MEDIA) {
      throw ReviewErrors.invalid("At most " + MAX_MEDIA + " photos per review");
    }
    String prefix = "reviews/" + userId + "/";
    for (String key : keys) {
      boolean owned =
          key.startsWith(prefix) && MEDIA_NAME.matcher(key.substring(prefix.length())).matches();
      if (!owned) {
        throw ReviewErrors.invalid("Photo key is not an upload of yours");
      }
    }
    if (new HashSet<>(keys).size() != keys.size()) {
      throw ReviewErrors.invalid("Duplicate photo key");
    }
  }
}
