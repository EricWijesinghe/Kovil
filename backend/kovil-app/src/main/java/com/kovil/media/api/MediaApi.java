package com.kovil.media.api;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What other modules call. Callers store media ids, never keys or URLs, and never trust a
 * client-supplied key.
 */
public interface MediaApi {

  /**
   * Throws unless every id is an approved, READY upload owned by {@code ownerId} with the given
   * purpose. Foreign and unknown ids both fail as NOT_FOUND. Duplicates are rejected.
   */
  void requireReadyOwned(long ownerId, MediaPurpose purpose, List<UUID> ids);

  /** CDN views for approved public-purpose assets. Unknown, private or unready ids are omitted. */
  List<MediaView> publicViews(List<UUID> ids);

  /**
   * Short-lived signed GET URLs for READY, approved assets of one purpose. For callers that have
   * already checked that the asset is shared with the reader (chat thread members, C-33); the
   * owner-scoped endpoints are not enough for the other party. Unknown or other-purpose ids are
   * omitted.
   */
  Map<UUID, String> signedUrls(MediaPurpose purpose, List<UUID> ids);
}
