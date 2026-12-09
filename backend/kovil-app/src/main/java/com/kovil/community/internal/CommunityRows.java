package com.kovil.community.internal;

import com.kovil.community.api.CommunityDtos.ReportedPost;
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
      String body,
      String photoKey,
      long likeCount,
      long commentCount,
      boolean liked,
      boolean saved,
      Instant createdAt) {}

  record CommentRow(
      long id,
      UUID publicId,
      long authorId,
      String authorName,
      String body,
      Instant createdAt,
      String authorLocale) {}

  record PostRef(long id, long authorId, String status) {}

  /** A staff queue row with its internal id, which is the cursor position. */
  record ReportedRow(long id, ReportedPost post) {}

  record CommentRef(long id, long postId, long authorId) {}

  record ProductTagRow(long postId, UUID productId, String title, long priceKrw) {}
}
