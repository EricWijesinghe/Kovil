package com.kovil.community.internal;

import static com.kovil.community.api.CommunityDtos.KIND_OOTD;
import static com.kovil.community.api.CommunityDtos.KIND_QUESTION;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityApi;
import com.kovil.community.api.CommunityDtos.CommentView;
import com.kovil.community.api.CommunityDtos.NewComment;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.api.CommunityDtos.NewSeedPost;
import com.kovil.community.api.CommunityDtos.PostView;
import com.kovil.community.api.CommunityDtos.ProductTag;
import com.kovil.community.api.CommunityPermissions;
import com.kovil.community.internal.CommunityRows.CommentRef;
import com.kovil.community.internal.CommunityRows.CommentRow;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.community.internal.CommunityRows.PostRow;
import com.kovil.community.internal.CommunityRows.ProductTagRow;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import com.kovil.shared.web.RequestParams;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

  static final String OPERATOR_NAME = "Kovil";
  static final int SEED_LIMIT = 50;

  private final CommunityRepository repo;
  private final RateLimiter rateLimiter;
  private final AuditWriter audit;

  CommunityService(CommunityRepository repo, RateLimiter rateLimiter, AuditWriter audit) {
    this.repo = repo;
    this.rateLimiter = rateLimiter;
    this.audit = audit;
  }

  @Override
  @Transactional(readOnly = true)
  public CursorPage<PostView> listPosts(long viewerId, String kind, String cursor, Integer limit) {
    String k = kindOf(kind);
    int size = Limit.clamp(limit);
    long after = CommunityErrors.afterId(cursor, Long.MAX_VALUE);
    List<PostRow> pinned = after == Long.MAX_VALUE ? repo.listPinned(viewerId, k) : List.of();
    List<PostRow> rows = repo.listPosts(viewerId, k, after, size + 1);
    CursorPage<PostRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    List<PostView> views = new ArrayList<>(toViews(viewerId, pinned));
    views.addAll(toViews(viewerId, page.items()));
    return new CursorPage<>(views, page.nextCursor());
  }

  /** Operator posts for the console, pinned first. */
  @Transactional(readOnly = true)
  public List<PostView> listSeedPosts() {
    return toViews(CommunityPermissions.NO_VIEWER, repo.listSeedPosts(SEED_LIMIT));
  }

  /**
   * Writes an operator post. The author is the acting operator account; the view shows
   * OPERATOR_NAME.
   */
  @Transactional
  public UUID createSeedPost(Actor actor, NewSeedPost request) {
    String kind = kindOf(request.kind());
    String body = cleanText(request.body(), MAX_POST_BODY);
    String photo = RequestParams.blankToNull(request.photoKey());
    List<Long> liveIds = liveTags(request.productIds());
    UUID publicId = Ids.newUuidV7();
    long postId =
        repo.insertPost(actor.userId(), kind, body, photo, publicId, true, request.pinned());
    for (long productId : liveIds) {
      repo.insertPostProduct(postId, productId);
    }
    audit(actor, "COMMUNITY_SEED_CREATE", publicId, "{\"pinned\":" + request.pinned() + "}");
    return publicId;
  }

  /** Pins or unpins an operator post. Only operator posts can be pinned. */
  @Transactional
  public void setSeedPinned(Actor actor, UUID postId, boolean pinned) {
    PostRef post = anyPost(postId);
    if (!post.seed()) {
      throw CommunityErrors.invalid("Only operator posts can be pinned");
    }
    repo.setPinned(post.id(), pinned);
    audit(
        actor, pinned ? "COMMUNITY_PIN" : "COMMUNITY_UNPIN", postId, "{\"pinned\":" + pinned + "}");
  }

  /** {@code afterJson} must be a JSON object: the audit after-state column is jsonb. */
  private void audit(Actor actor, String action, UUID postId, String afterJson) {
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            "community_post",
            postId.toString(),
            null,
            null,
            afterJson));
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

  @Override
  @Transactional
  public UUID createPost(long authorId, NewPost request) {
    rateLimiter.consume(String.valueOf(authorId), WRITE_RULE);
    String kind = kindOf(request.kind());
    String body = cleanText(request.body(), MAX_POST_BODY);
    String photo = RequestParams.blankToNull(request.photoKey());
    if (KIND_OOTD.equals(kind) && photo == null) {
      throw CommunityErrors.invalid("An OOTD post needs a photo");
    }
    List<Long> liveIds = liveTags(request.productIds());
    UUID publicId = Ids.newUuidV7();
    long postId = repo.insertPost(authorId, kind, body, photo, publicId, false, false);
    for (long productId : liveIds) {
      repo.insertPostProduct(postId, productId);
    }
    return publicId;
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

  @Override
  @Transactional
  public UUID addComment(long authorId, UUID postId, NewComment request) {
    rateLimiter.consume(String.valueOf(authorId), WRITE_RULE);
    PostRef post = visiblePost(postId);
    String body = cleanText(request.body(), MAX_COMMENT_BODY);
    UUID publicId = Ids.newUuidV7();
    repo.insertComment(post.id(), authorId, body, publicId);
    repo.bumpCommentCount(post.id(), 1);
    return publicId;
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
    return rows.stream()
        .map(
            r ->
                new PostView(
                    r.publicId(),
                    r.kind(),
                    r.seed() ? OPERATOR_NAME : nameOf(r.authorName()),
                    r.body(),
                    r.photoKey(),
                    tags.getOrDefault(r.id(), List.of()),
                    r.likeCount(),
                    r.commentCount(),
                    r.liked(),
                    r.saved(),
                    r.authorId() == viewerId,
                    r.pinned(),
                    r.seed(),
                    r.createdAt()))
        .toList();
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

  private List<Long> liveTags(List<UUID> requested) {
    List<UUID> tagIds = distinctTags(requested);
    List<Long> liveIds = tagIds.isEmpty() ? List.of() : repo.liveProductIds(tagIds);
    if (liveIds.size() != tagIds.size()) {
      throw CommunityErrors.invalid("Only live products can be tagged");
    }
    return liveIds;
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
