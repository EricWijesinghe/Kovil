package com.kovil.media.internal;

import com.kovil.media.api.MediaDtos.MediaAssetView;
import com.kovil.media.api.MediaView;
import com.kovil.media.internal.MediaRepository.MediaRow;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Maps rows to API views. Public purposes get CDN URLs; private purposes get signed GETs. */
@Component
class MediaViews {

  static final String READY = "READY";
  static final String APPROVED = "APPROVED";

  private final ObjectStorage storage;
  private final MediaProperties props;
  private final Clock clock;

  MediaViews(ObjectStorage storage, MediaProperties props, Clock clock) {
    this.storage = storage;
    this.props = props;
    this.clock = clock;
  }

  static boolean isPublicReady(MediaRow row) {
    return row.purpose().publicVariants()
        && READY.equals(row.status())
        && APPROVED.equals(row.moderationStatus());
  }

  MediaAssetView asset(MediaRow row) {
    if (!READY.equals(row.status())) {
      return assetView(row, Map.of(), null);
    }
    if (row.purpose().publicVariants()) {
      return assetView(row, publicUrls(row), null);
    }
    String url =
        storage.presignGet(
            MediaPolicy.variantKey(row.purpose(), row.id(), ImageVariant.LARGE),
            props.downloadTtl());
    return assetView(row, Map.of("large", url), clock.instant().plus(props.downloadTtl()));
  }

  MediaView publicView(MediaRow row) {
    Map<String, String> urls = publicUrls(row);
    return new MediaView(
        row.id(),
        row.purpose(),
        urls.get(ImageVariant.THUMBNAIL.label()),
        urls.get(ImageVariant.MEDIUM.label()),
        urls.get(ImageVariant.LARGE.label()));
  }

  private Map<String, String> publicUrls(MediaRow row) {
    Map<String, String> urls = new LinkedHashMap<>();
    for (ImageVariant variant : MediaPolicy.variantsFor(row.purpose())) {
      String key = MediaPolicy.variantKey(row.purpose(), row.id(), variant);
      urls.put(variant.label(), publicBaseUrl() + "/" + key);
    }
    return urls;
  }

  private String publicBaseUrl() {
    String base = props.publicBaseUrl();
    return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
  }

  private static MediaAssetView assetView(
      MediaRow row, Map<String, String> urls, Instant expiresAt) {
    return new MediaAssetView(
        row.id(), row.purpose(), row.status(), row.moderationStatus(), urls, expiresAt);
  }
}
