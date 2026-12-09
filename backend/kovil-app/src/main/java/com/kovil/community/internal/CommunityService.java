package com.kovil.community.internal;

import static com.kovil.community.api.CommunityDtos.KIND_OOTD;
import static com.kovil.community.api.CommunityDtos.KIND_QUESTION;

import com.kovil.community.api.CommunityApi;
import com.kovil.community.api.CommunityDtos.CommentView;
import com.kovil.community.api.CommunityDtos.CreatedComment;
import com.kovil.community.api.CommunityDtos.CreatedPost;
import com.kovil.community.api.CommunityDtos.NewComment;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.api.CommunityDtos.PostView;
import com.kovil.community.api.CommunityDtos.ProductTag;
import com.kovil.community.api.CommunityDtos.PurchasedProduct;
import com.kovil.community.internal.CommunityRows.CommentRef;
import com.kovil.community.internal.CommunityRows.CommentRow;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.community.internal.CommunityRows.PostRow;
import com.kovil.community.internal.CommunityRows.ProductTagRow;
import com.kovil.loyalty.api.LoyaltyApi;
import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.media.api.MediaView;
import com.kovil.review.api.ReviewPurchasePort;
import com.kovil.review.api.ReviewPurchasePort.DeliveredProduct;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Community posts, questions, comments, likes, saves, reports and blocks. */
@Service
public class CommunityService implements CommunityApi {

  static final RateRule WRITE_RULE = new RateRule("community.write", 60, Duration.ofHours(1));
  static final int MAX_TAGS = 5;
  static final int MAX_POST_BODY = 2000;
  static final int MAX_COMMENT_BODY = 1000;
  static final int MAX_REASON = 500;

  private final CommunityRepository repo;
  private final RateLimiter rateLimiter;
  private final MediaApi media;
  private final LoyaltyApi loyalty;
  private final ReviewPurchasePort purchases;

  CommunityService(
      CommunityRepository repo,
      RateLimiter rateLimiter,
      MediaApi media,
      LoyaltyApi loyalty,
      ReviewPurchasePort purchases) {
    this.repo = repo;
    this.rateLimiter = rateLimiter;
    this.media = media;
    this.loyalty = loyalty;
    this.purchases = purchases;
  }

  /** Verified purchases the member may tag; the picker shows these first, as points-eligible. */
  @Transactional(readOnly = true)
  public List<PurchasedProduct> tagCandidates(long viewerId) {
    return purchases.deliveredProducts(viewerId).stream().map(CommunityService::candidate).toList();
  }

  private static PurchasedProduct candidate(DeliveredProduct p) {
    return new PurchasedProduct(p.productId(), p.title(), p.priceKrw(), p.deliveredAt());
  }

  @Override
  @Transactional(readOnly = true)
  public CursorPage<PostView> listPosts(long viewerId, String kind, String cursor, Integer limit) {
    String k = kindOf(kind);
    int size = Limit.clamp(limit);
    List<PostRow> rows =
        repo.listPosts(viewerId, k, CommunityErrors.afterId(cursor, Long.MAX_VALUE), size + 1);
    CursorPage<PostRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(toViews(viewerId, page.items()), page.nextCursor());
  }

  /** The caller's own posts, hidden ones included, so moderation on them is visible. */
  @Transactional(readOnly = true)
  public CursorPage<PostView> listMine(long viewerId, String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    List<PostRow> rows =
        repo.listMine(viewerId, CommunityErrors.afterId(cursor, Long.MAX_VALUE), size + 1);
    CursorPage<PostRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(toViews(viewerId, page.items()), page.nextCursor());
  }

  @Override
  @Transactional(readOnly = true)
  public PostView findPost(long viewerId, UUID postId) {
    PostRow row = repo.findPost(viewerId, postId).orElseThrow(CommunityErrors::postNotFound);
    return toViews(viewerId, List.of(row)).get(0);
  }

  /** Photo must be a ready upload of this author; OOTD tags of verified purchases earn points. */
  @Override
  @Transactional
  public CreatedPost createPost(long authorId, NewPost request) {
    rateLimiter.consume(String.valueOf(authorId), WRITE_RULE);
    String kind = kindOf(request.kind());
    String body = cleanText(request.body(), MAX_POST_BODY);
    UUID photo = request.photoMediaId();
    if (KIND_OOTD.equals(kind) && photo == null) {
      throw CommunityErrors.invalid("An OOTD post needs a photo");
    }
    if (photo != null) {
      media.requireReadyOwned(authorId, MediaPurpose.COMMUNITY, List.of(photo));
    }
    List<UUID> tagIds = distinctTags(request.productIds());
    List<Long> liveIds = tagIds.isEmpty() ? List.of() : repo.liveProductIds(tagIds);
    if (liveIds.size() != tagIds.size()) {
      throw CommunityErrors.invalid("Only live products can be tagged");
    }
    UUID publicId = Ids.newUuidV7();
    long postId = repo.insertPost(authorId, kind, body, photo, publicId);
    for (long productId : liveIds) {
      repo.insertPostProduct(postId, productId);
    }
    long points = KIND_OOTD.equals(kind) ? rewardOotd(authorId, tagIds) : 0L;
    return new CreatedPost(publicId, points);
  }

  /** Loyalty verifies each tag against the order tables; unverified tags earn nothing. */
  private long rewardOotd(long authorId, List<UUID> tagIds) {
    return tagIds.isEmpty() ? 0L : loyalty.earnOotd(authorId, tagIds);
  }

  @Override
  @Transactional
  public void editPost(long authorId, UUID postId, String body) {
    PostRef post = ownPost(authorId, postId);
    repo.updateBody(post.id(), cleanText(body, MAX_POST_BODY));
  }

  @Override
  @Transactional
  public void deletePost(long authorId, UUID postId) {
    PostRef post = ownPost(authorId, postId);
    repo.setStatus(post.id(), "DELETED");
  }

  @Override
  @Transactional(readOnly = true)
  public CursorPage<CommentView> listComments(
      long viewerId, UUID postId, String cursor, Integer limit) {
    PostRef post = visiblePost(postId);
    int size = Limit.clamp(limit);
    List<CommentRow> rows =
        repo.listComments(viewerId, post.id(), CommunityErrors.afterId(cursor, 0L), size + 1);
    CursorPage<CommentRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    List<CommentView> views =
        page.items().stream()
            .map(
                r ->
                    new CommentView(
                        r.publicId(),
                        nameOf(r.authorName()),
                        r.body(),
                        r.authorId() == viewerId,
                        r.createdAt()))
            .toList();
    return new CursorPage<>(views, page.nextCursor());
  }

  /** Comments on one's own post earn nothing; everything else goes through the daily cap. */
  @Override
  @Transactional
  public CreatedComment addComment(long authorId, UUID postId, NewComment request) {
    rateLimiter.consume(String.valueOf(authorId), WRITE_RULE);
    PostRef post = visiblePost(postId);
    String body = cleanText(request.body(), MAX_COMMENT_BODY);
    UUID publicId = Ids.newUuidV7();
    long commentId = repo.insertComment(post.id(), authorId, body, publicId);
    repo.bumpCommentCount(post.id(), 1);
    long points = post.authorId() == authorId ? 0L : loyalty.earnComment(authorId, commentId);
    return new CreatedComment(publicId, points);
  }

  @Override
  @Transactional
  public void deleteComment(long authorId, UUID commentId) {
    CommentRef comment = repo.commentRef(commentId).orElseThrow(CommunityErrors::commentNotFound);
    if (comment.authorId() != authorId) {
      throw CommunityErrors.notAuthor();
    }
    repo.hideComment(comment.id());
    repo.bumpCommentCount(comment.postId(), -1);
  }

  /** Like is idempotent; the counter moves only when a row was really written. */
  @Transactional
  public void like(long actorId, UUID postId) {
    rateLimiter.consume(String.valueOf(actorId), WRITE_RULE);
    PostRef post = visiblePost(postId);
    if (repo.insertLike(actorId, post.id())) {
      repo.bumpLikeCount(post.id(), 1);
    }
  }

  @Transactional
  public void unlike(long actorId, UUID postId) {
    rateLimiter.consume(String.valueOf(actorId), WRITE_RULE);
    PostRef post = anyPost(postId);
    if (repo.deleteLike(actorId, post.id())) {
      repo.bumpLikeCount(post.id(), -1);
    }
  }

  @Transactional
  public void save(long actorId, UUID postId) {
    rateLimiter.consume(String.valueOf(actorId), WRITE_RULE);
    repo.upsertSave(actorId, visiblePost(postId).id());
  }

  @Transactional
  public void unsave(long actorId, UUID postId) {
    repo.deleteSave(actorId, anyPost(postId).id());
  }

  /** One report per reporter. The post is hidden once it reaches the auto-hide threshold (#224). */
  @Transactional
  public void report(long actorId, UUID postId, String reason) {
    rateLimiter.consume(String.valueOf(actorId), WRITE_RULE);
    PostRef post = visiblePost(postId);
    if (post.authorId() == actorId) {
      throw CommunityErrors.invalid("You cannot report your own post");
    }
    String text = cleanReason(reason);
    if (!repo.insertReport(actorId, post.id(), text)) {
      return;
    }
    long count = repo.bumpReportCount(post.id());
    if (ModerationPolicy.shouldAutoHide(count)) {
      repo.setStatus(post.id(), "HIDDEN");
    }
  }

  /** Hides every post and comment by this author from the actor. Idempotent. */
  @Transactional
  public void block(long actorId, UUID postId) {
    PostRef post = anyPost(postId);
    if (post.authorId() == actorId) {
      throw CommunityErrors.invalid("You cannot block yourself");
    }
    repo.insertBlock(actorId, post.authorId());
  }

  @Transactional
  public void unblock(long actorId, UUID postId) {
    repo.deleteBlock(actorId, anyPost(postId).authorId());
  }

  private PostRef visiblePost(UUID postId) {
    return repo.postRef(postId)
        .filter(p -> "VISIBLE".equals(p.status()))
        .orElseThrow(CommunityErrors::postNotFound);
  }

  private PostRef anyPost(UUID postId) {
    return repo.postRef(postId)
        .filter(p -> !"DELETED".equals(p.status()))
        .orElseThrow(CommunityErrors::postNotFound);
  }

  private PostRef ownPost(long authorId, UUID postId) {
    PostRef post = anyPost(postId);
    if (post.authorId() != authorId) {
      throw CommunityErrors.notAuthor();
    }
    return post;
  }

  private List<PostView> toViews(long viewerId, List<PostRow> rows) {
    List<Long> ids = rows.stream().map(PostRow::id).toList();
    Map<Long, List<ProductTag>> tags = new HashMap<>();
    for (ProductTagRow t : repo.productTags(ids)) {
      tags.computeIfAbsent(t.postId(), k -> new ArrayList<>())
          .add(new ProductTag(t.productId(), t.title(), t.priceKrw()));
    }
    Map<UUID, String> photos = photoUrls(rows);
    return rows.stream()
        .map(
            r ->
                new PostView(
                    r.publicId(),
                    r.kind(),
                    nameOf(r.authorName()),
                    r.body(),
                    photos.get(r.photoMediaId()),
                    tags.getOrDefault(r.id(), List.of()),
                    r.likeCount(),
                    r.commentCount(),
                    r.liked(),
                    r.saved(),
                    r.authorId() == viewerId,
                    r.createdAt()))
        .toList();
  }

  /** CDN medium variant per ready public photo; unready or private photos have no URL. */
  private Map<UUID, String> photoUrls(List<PostRow> rows) {
    List<UUID> photoIds =
        rows.stream().map(PostRow::photoMediaId).filter(Objects::nonNull).distinct().toList();
    Map<UUID, String> urls = new HashMap<>();
    for (MediaView view : media.publicViews(photoIds)) {
      urls.put(view.id(), view.mediumUrl());
    }
    return urls;
  }

  private static String kindOf(String kind) {
    if (kind == null || kind.isBlank()) {
      return KIND_OOTD;
    }
    return switch (kind) {
      case KIND_OOTD, KIND_QUESTION -> kind;
      default -> throw CommunityErrors.invalid("Unknown post kind");
    };
  }

  private static List<UUID> distinctTags(List<UUID> requested) {
    List<UUID> tags = requested == null ? List.of() : requested.stream().distinct().toList();
    if (tags.size() > MAX_TAGS) {
      throw CommunityErrors.invalid("A post can tag up to " + MAX_TAGS + " products");
    }
    return tags;
  }

  /**
   * Trims, bounds the length and screens for prohibited wording. The error never echoes the term.
   */
  static String cleanText(String raw, int max) {
    String text = raw == null ? "" : raw.strip();
    if (text.isEmpty() || text.length() > max) {
      throw CommunityErrors.invalid("Text must be 1 to " + max + " characters");
    }
    if (ProhibitedWordFilter.find(text).isPresent()) {
      throw CommunityErrors.invalid("Text contains prohibited wording");
    }
    return text;
  }

  private static String cleanReason(String raw) {
    String text = raw == null ? "" : raw.strip();
    if (text.isEmpty() || text.length() > MAX_REASON) {
      throw CommunityErrors.invalid("Reason must be 1 to " + MAX_REASON + " characters");
    }
    return text;
  }

  /** Empty display names fall back to an empty string; the client shows a localized label. */
  private static String nameOf(String name) {
    return name == null ? "" : name;
  }
}
