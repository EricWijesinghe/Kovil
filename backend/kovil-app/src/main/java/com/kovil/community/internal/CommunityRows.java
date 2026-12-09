package com.kovil.community.internal;

import java.time.Instant;
import java.util.UUID;

/** Row shapes read by {@link CommunityRepository}. Internal ids never leave this module. */
final class CommunityRows {

  private CommunityRows() {}

  record PostRow(
      long id,
      UUID publicId,
      long authorId,
      String kind,
      String authorName,
      String body,
      String photoKey,
      long likeCount,
      long commentCount,
      boolean liked,
      boolean saved,
      boolean seed,
      boolean pinned,
      Instant createdAt) {}

  record CommentRow(
      long id, UUID publicId, long authorId, String authorName, String body, Instant createdAt) {}

  record PostRef(long id, long authorId, String status, boolean seed) {}

  record CommentRef(long id, long postId, long authorId) {}

  record ProductTagRow(long postId, UUID productId, String title, long priceKrw) {}
}
