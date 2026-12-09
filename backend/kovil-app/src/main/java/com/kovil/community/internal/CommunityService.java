package com.kovil.community.internal;

import static com.kovil.community.api.CommunityDtos.KIND_OOTD;
import static com.kovil.community.api.CommunityDtos.KIND_QUESTION;
import static com.kovil.community.api.CommunityDtos.REPORT_REASONS;
import static com.kovil.community.api.CommunityDtos.TOPICS;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityApi;
import com.kovil.community.api.CommunityDtos.CommentView;
import com.kovil.community.api.CommunityDtos.ModerationAction;
import com.kovil.community.api.CommunityDtos.NewComment;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.api.CommunityDtos.PostView;
import com.kovil.community.api.CommunityDtos.ProductTag;
import com.kovil.community.api.CommunityDtos.ReportedPost;
import com.kovil.community.api.CommunityEvents;
import com.kovil.community.internal.CommunityRows.CommentRef;
import com.kovil.community.internal.CommunityRows.CommentRow;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.community.internal.CommunityRows.PostRow;
import com.kovil.community.internal.CommunityRows.ProductTagRow;
import com.kovil.community.internal.CommunityRows.ReportedRow;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import com.kovil.shared.web.RequestParams;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationResult;
import com.kovil.trust.api.TrustStatus;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Community posts, questions, comments, likes, saves, reports and blocks. */
@Service
public class CommunityService implements CommunityApi {

  static final RateRule WRITE_RULE = new RateRule("community.write", 60, Duration.ofHours(1));
  static final int MAX_TAGS = 5;
  static final int MAX_POST_BODY = 2000;
  static final int MAX_COMMENT_BODY = 1000;

  private final CommunityRepository repo;
  private final RateLimiter rateLimiter;
  private final TranslationApi translation;
  private final ApplicationEventPublisher events;
  private final TrustStatus trust;
  private final AuditWriter audit;

  CommunityService(
      CommunityRepository repo,
      RateLimiter rateLimiter,
      TranslationApi translation,
      ApplicationEventPublisher events,
      TrustStatus trust,
      AuditWriter audit) {
    this.repo = repo;
    this.rateLimiter = rateLimiter;
    this.translation = translation;
    this.events = events;
    this.trust = trust;
    this.audit = audit;
  }

  @Override
  @Transactional(readOnly = true)
  public CursorPage<PostView> listPosts(
      long viewerId, String kind, String topic, String lang, String cursor, Integer limit) {
    String k = kindOf(kind);
    String t = topicFilter(k, topic);
    int size = Limit.clamp(limit);
    List<PostRow> rows =
        repo.listPosts(viewerId, k, t, CommunityErrors.afterId(cursor, Long.MAX_VALUE), size + 1);
    CursorPage<PostRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(toViews(viewerId, page.items(), localeOf(lang)), page.nextCursor());
  }

  /** The caller's own posts, hidden ones included, so moderation on them is visible. */
  @Transactional(readOnly = true)
  public CursorPage<PostView> listMine(long viewerId, String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    List<PostRow> rows =
        repo.listMine(viewerId, CommunityErrors.afterId(cursor, Long.MAX_VALUE), size + 1);
    CursorPage<PostRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(toViews(viewerId, page.items(), null), page.nextCursor());
  }

  @Override
  @Transactional(readOnly = true)
  public PostView findPost(long viewerId, UUID postId, String lang) {
    PostRow row = repo.findPost(viewerId, postId).orElseThrow(CommunityErrors::postNotFound);
    return toViews(viewerId, List.of(row), localeOf(lang)).get(0);
  }

  @Override
  @Transactional
  public UUID createPost(long authorId, NewPost request) {
    rateLimiter.consume(String.valueOf(authorId), WRITE_RULE);
    if (trust.postingRestricted(authorId)) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, "COMMUNITY_POSTING_RESTRICTED", "Posting is restricted");
    }
    String kind = kindOf(request.kind());
    String body = cleanText(request.body(), MAX_POST_BODY);
    String photo = RequestParams.blankToNull(request.photoKey());
    if (KIND_OOTD.equals(kind) && photo == null) {
      throw CommunityErrors.invalid("An OOTD post needs a photo");
    }
    String topic = KIND_QUESTION.equals(kind) ? topicOf(request.topic()) : null;
    if (!KIND_QUESTION.equals(kind) && RequestParams.blankToNull(request.topic()) != null) {
      throw CommunityErrors.invalid("Only questions have a topic");
    }
    List<UUID> tagIds = distinctTags(request.productIds());
    List<Long> liveIds = tagIds.isEmpty() ? List.of() : repo.liveProductIds(tagIds);
    if (liveIds.size() != tagIds.size()) {
      throw CommunityErrors.invalid("Only live products can be tagged");
    }
    UUID publicId = Ids.newUuidV7();
    long postId =
        repo.insertPost(authorId, kind, topic, localeOf(request.lang()), body, photo, publicId);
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
    events.publishEvent(new CommunityEvents.PostRemoved(authorId, postId, "DELETED"));
  }

  @Override
  @Transactional(readOnly = true)
  public CursorPage<CommentView> listComments(
      long viewerId, UUID postId, String lang, String cursor, Integer limit) {
    PostRef post = visiblePost(postId);
    int size = Limit.clamp(limit);
    List<CommentRow> rows =
        repo.listComments(viewerId, post.id(), CommunityErrors.afterId(cursor, 0L), size + 1);
    CursorPage<CommentRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    String viewerLang = localeOf(lang);
    List<CommentView> views =
        page.items().stream()
            .map(
                r -> {
                  Rendered text = render(r.body(), r.authorLocale(), viewerLang);
                  return new CommentView(
                      r.publicId(),
                      nameOf(r.authorName()),
                      text.body(),
                      r.authorId() == viewerId,
                      r.createdAt(),
                      text.translatedFrom());
                })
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
    repo.insertComment(post.id(), authorId, localeOf(request.lang()), body, publicId);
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
    String code = reasonOf(reason);
    if (!repo.insertReport(actorId, post.id(), code)) {
      return;
    }
    long count = repo.bumpReportCount(post.id());
    if (ModerationPolicy.shouldAutoHide(count)) {
      repo.setStatus(post.id(), "HIDDEN");
      events.publishEvent(new CommunityEvents.PostRemoved(post.authorId(), postId, "HIDDEN"));
    }
  }

  /** Staff queue: posts with reports, newest first, cursor-paged. */
  @Transactional(readOnly = true)
  public CursorPage<ReportedPost> reportedPosts(String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    List<ReportedRow> rows =
        repo.reportedPosts(CommunityErrors.afterId(cursor, Long.MAX_VALUE), size + 1);
    CursorPage<ReportedRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(
        page.items().stream().map(ReportedRow::post).toList(), page.nextCursor());
  }

  /**
   * Staff hide or delete. Reclaims points through PostRemoved like a self-delete. A repeat of the
   * same action is a no-op; a deleted post cannot be restored here.
   */
  @Transactional
  public void moderate(Actor actor, UUID postId, ModerationAction action) {
    PostRef post = repo.postRef(postId).orElseThrow(CommunityErrors::postNotFound);
    String target = action == ModerationAction.HIDE ? "HIDDEN" : "DELETED";
    if (target.equals(post.status())) {
      return;
    }
    if ("DELETED".equals(post.status())) {
      throw CommunityErrors.conflict("Post is already deleted");
    }
    repo.setStatus(post.id(), target);
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            "COMMUNITY_POST_" + target,
            "community_post",
            postId.toString(),
            null,
            null,
            null));
    events.publishEvent(new CommunityEvents.PostRemoved(post.authorId(), postId, target));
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

  private List<PostView> toViews(long viewerId, List<PostRow> rows, String viewerLang) {
    List<Long> ids = rows.stream().map(PostRow::id).toList();
    Map<Long, List<ProductTag>> tags = new HashMap<>();
    for (ProductTagRow t : repo.productTags(ids)) {
      tags.computeIfAbsent(t.postId(), k -> new ArrayList<>())
          .add(new ProductTag(t.productId(), t.title(), t.priceKrw()));
    }
    return rows.stream()
        .map(
            r -> {
              Rendered text = render(r.body(), r.authorLocale(), viewerLang);
              return new PostView(
                  r.publicId(),
                  r.kind(),
                  r.topic(),
                  nameOf(r.authorName()),
                  text.body(),
                  r.photoKey(),
                  tags.getOrDefault(r.id(), List.of()),
                  r.likeCount(),
                  r.commentCount(),
                  r.liked(),
                  r.saved(),
                  r.authorId() == viewerId,
                  r.createdAt(),
                  text.translatedFrom());
            })
        .toList();
  }

  /** A body as the viewer should read it: translated when the author wrote in another language. */
  record Rendered(String body, String translatedFrom) {}

  /**
   * Machine-translates a body into the viewer's language (en or ko; other languages read en). A
   * failed or skipped translation shows the original text with no source label.
   */
  Rendered render(String body, String authorLocale, String viewerLang) {
    if (authorLocale == null || viewerLang == null || authorLocale.equals(viewerLang)) {
      return new Rendered(body, null);
    }
    String target = "ko".equals(viewerLang) ? "ko" : "en";
    if (target.equals(authorLocale)) {
      return new Rendered(body, null);
    }
    try {
      TranslationResult result = translation.translate(body, target);
      if (result.outcome() == TranslationResult.Outcome.FALLBACK_ORIGINAL
          || result.outcome() == TranslationResult.Outcome.UNCHANGED) {
        return new Rendered(body, null);
      }
      return new Rendered(result.text(), authorLocale);
    } catch (TranslationInputException e) {
      return new Rendered(body, null);
    }
  }

  /** Topic chips filter questions only; OOTD feeds take no topic. */
  private static String topicFilter(String kind, String topic) {
    if (RequestParams.blankToNull(topic) == null) {
      return null;
    }
    if (!KIND_QUESTION.equals(kind)) {
      throw CommunityErrors.invalid("Only questions have a topic");
    }
    return topicOf(topic);
  }

  private static String topicOf(String raw) {
    String topic = RequestParams.blankToNull(raw);
    if (topic == null) {
      return null;
    }
    if (!TOPICS.contains(topic)) {
      throw CommunityErrors.invalid("Unknown question topic");
    }
    return topic;
  }

  /** A report reason is one of the fixed codes; free text is not stored. */
  private static String reasonOf(String raw) {
    if (raw == null || !REPORT_REASONS.contains(raw)) {
      throw CommunityErrors.invalid("Unknown report reason");
    }
    return raw;
  }

  /** Two-letter lowercase language code from the client, or null when absent or malformed. */
  static String localeOf(String raw) {
    String lang = RequestParams.blankToNull(raw);
    return lang != null && lang.matches("[a-z]{2}") ? lang : null;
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

  /** Empty display names fall back to an empty string; the client shows a localized label. */
  private static String nameOf(String name) {
    return name == null ? "" : name;
  }
}
