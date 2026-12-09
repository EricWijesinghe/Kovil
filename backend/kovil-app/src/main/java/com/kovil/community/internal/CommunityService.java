package com.kovil.community.internal;

import static com.kovil.community.api.CommunityDtos.KIND_OOTD;
import static com.kovil.community.api.CommunityDtos.KIND_QUESTION;
import static com.kovil.community.api.CommunityDtos.REPORT_REASONS;
import static com.kovil.community.api.CommunityDtos.TOPICS;

import com.kovil.community.api.CommunityApi;
import com.kovil.community.api.CommunityDtos.CommentView;
import com.kovil.community.api.CommunityDtos.NewComment;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.api.CommunityDtos.PostView;
import com.kovil.community.api.CommunityDtos.ProductTag;
import com.kovil.community.api.CommunityDtos.SeedPost;
import com.kovil.community.api.CommunityEvents;
import com.kovil.community.internal.CommunityRows.CommentRef;
import com.kovil.community.internal.CommunityRows.CommentRow;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.community.internal.CommunityRows.PostRow;
import com.kovil.community.internal.CommunityRows.ProductTagRow;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import com.kovil.shared.web.RequestParams;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationResult;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Community posts, questions, comments, likes, saves, reports and blocks. */
@Service
public class CommunityService implements CommunityApi {

  static final RateRule WRITE_RULE = new RateRule("community.write", 60, Duration.ofHours(1));
  static final int MAX_TAGS = 5;
  static final int MAX_POST_BODY = 2000;
  static final int MAX_PINNED_ON_FEED = 5;
  static final String AUTHOR_USER = "USER";
  static final String AUTHOR_KOVIL = "KOVIL";
  static final int MAX_COMMENT_BODY = 1000;

  private final CommunityRepository repo;
  private final CommunityModerationRepository moderation;
  private final RateLimiter rateLimiter;
  private final TranslationApi translation;
  private final ApplicationEventPublisher events;

  CommunityService(
      CommunityRepository repo,
      CommunityModerationRepository moderation,
      RateLimiter rateLimiter,
      TranslationApi translation,
      ApplicationEventPublisher events) {
    this.repo = repo;
    this.moderation = moderation;
    this.rateLimiter = rateLimiter;
    this.translation = translation;
    this.events = events;
  }

  @Override
  @Transactional(readOnly = true)
  public CursorPage<PostView> listPosts(
      long viewerId, String kind, String topic, String lang, String cursor, Integer limit) {
    String k = kindOf(kind);
    String t = topicFilter(k, topic);
    int size = Limit.clamp(limit);
    List<PostRow> pinned =
        cursor == null ? repo.listPinned(viewerId, k, t, MAX_PINNED_ON_FEED) : List.of();
    List<PostRow> rows =
        repo.listPosts(viewerId, k, t, CommunityErrors.afterId(cursor, Long.MAX_VALUE), size + 1);
    CursorPage<PostRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    List<PostRow> items = new ArrayList<>(pinned);
    items.addAll(page.items());
    return new CursorPage<>(toViews(viewerId, items, localeOf(lang)), page.nextCursor());
  }

  /** Operator seed posts, newest first, for the console. */
  @Transactional(readOnly = true)
  public CursorPage<PostView> listOperatorPosts(long viewerId, String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    List<PostRow> rows =
        repo.listOperator(viewerId, CommunityErrors.afterId(cursor, Long.MAX_VALUE), size + 1);
    CursorPage<PostRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(toViews(viewerId, page.items(), null), page.nextCursor());
  }

  /** Creates an operator (Kovil account) post. No rate limit: operators are staff, not users. */
  @Transactional
  public UUID createOperatorPost(long operatorId, SeedPost request) {
    return publish(
        operatorId,
        new NewPost(
            request.kind(), null, request.body(), null, request.productIds(), request.lang()),
        AUTHOR_KOVIL,
        request.pinned());
  }

  @Transactional
  public void setOperatorPinned(UUID postId, boolean pinned) {
    if (!repo.setPinned(postId, pinned)) {
      throw CommunityErrors.postNotFound();
    }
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
    requireCanPost(authorId);
    rateLimiter.consume(String.valueOf(authorId), WRITE_RULE);
    return publish(authorId, request, AUTHOR_USER, false);
  }

  private UUID publish(long authorId, NewPost request, String authorKind, boolean pinned) {
    String kind = kindOf(request.kind());
    String body = cleanText(request.body(), MAX_POST_BODY);
    String photo = RequestParams.blankToNull(request.photoKey());
    if (KIND_OOTD.equals(kind) && photo == null && AUTHOR_USER.equals(authorKind)) {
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
        repo.insertPost(
            authorId,
            kind,
            topic,
            localeOf(request.lang()),
            body,
            photo,
            publicId,
            authorKind,
            pinned);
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
    requireCanPost(authorId);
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

  /** A member under a posting sanction (A-13) can read and like, but not post or comment. */
  private void requireCanPost(long authorId) {
    if (moderation.postingBlocked(authorId)) {
      throw CommunityErrors.postingBlocked();
    }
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
                  text.translatedFrom(),
                  r.pinned());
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
