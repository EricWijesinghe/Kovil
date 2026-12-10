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
      String topic,
      String authorLocale,
      String authorName,
      String authorCountry,
      boolean picked,
      String body,
      UUID photoMediaId,
      long likeCount,
      long commentCount,
      boolean liked,
      boolean saved,
      Instant createdAt,
      boolean pinned) {}

  record CommentRow(
      long id,
      UUID publicId,
      long authorId,
      String authorName,
      String body,
      Instant createdAt,
      String authorLocale) {}

  record PostRef(long id, long authorId, String status) {}

  record CommentRef(long id, long postId, long authorId) {}

  record ProductTagRow(long postId, UUID productId, String title, long priceKrw) {}
}
