package com.kovil.content;

import com.kovil.content.api.ContentDtos.PageRequest;
import com.kovil.content.api.ContentDtos.PageView;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.id.Ids;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CMS pages: validation on write, live-only filtering on public read. */
@Service
public class ContentService {

  static final int MAX_LIST = 50;
  static final String VALIDATION_FAILED = "VALIDATION_FAILED";
  private static final int DEFAULT_LIST = 20;

  private final ContentRepository repository;
  private final ContentValidator validator;

  public ContentService(ContentRepository repository, ContentValidator validator) {
    this.repository = repository;
    this.validator = validator;
  }

  @Transactional
  public UUID create(PageRequest r, long actorId) {
    failIfAny(validator.violations(upper(r.kind()), r.slug(), r.title(), r.body(), r.seoMeta()));
    UUID id = Ids.newUuidV7();
    try {
      repository.insert(
          id,
          upper(r.kind()),
          r.slug(),
          r.title(),
          r.body(),
          orEmpty(r.seoMeta()),
          r.publishAt(),
          actorId);
    } catch (DuplicateKeyException e) {
      throw new ProblemException(
          HttpStatus.CONFLICT, "SLUG_TAKEN", "slug already used for this kind");
    }
    return id;
  }

  /** Kind and slug stay as created; the rest is replaced and re-validated. */
  @Transactional
  public void update(UUID id, PageRequest r) {
    PageView current = requirePage(id);
    failIfAny(
        validator.violations(current.kind(), current.slug(), r.title(), r.body(), r.seoMeta()));
    repository.update(id, r.title(), r.body(), orEmpty(r.seoMeta()), r.publishAt());
  }

  @Transactional
  public void setStatus(UUID id, String status) {
    if (!List.of("DRAFT", "PUBLISHED", "ARCHIVED").contains(status)) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, "unknown status");
    }
    requirePage(id);
    repository.setStatus(id, status);
  }

  @Transactional(readOnly = true)
  public PageView admin(UUID id) {
    return requirePage(id);
  }

  @Transactional(readOnly = true)
  public List<PageView> listByStatus(String status, Integer limit) {
    return repository.listByStatus(status, clamp(limit));
  }

  @Transactional(readOnly = true)
  public PageView live(String kind, String slug) {
    return repository
        .findLive(upper(kind), slug)
        .orElseThrow(() -> ProblemException.notFound("page not found"));
  }

  @Transactional(readOnly = true)
  public List<PageView> listLive(String kind, Integer limit) {
    return repository.listLive(upper(kind), clamp(limit));
  }

  private PageView requirePage(UUID id) {
    return repository.find(id).orElseThrow(() -> ProblemException.notFound("page not found"));
  }

  static String upper(String kind) {
    return kind == null ? null : kind.toUpperCase(Locale.ROOT);
  }

  private static Map<String, String> orEmpty(Map<String, String> seo) {
    return seo == null ? Map.of() : seo;
  }

  static int clamp(Integer requested) {
    if (requested == null) {
      return DEFAULT_LIST;
    }
    return Math.max(1, Math.min(MAX_LIST, requested));
  }

  private static void failIfAny(List<String> errors) {
    if (!errors.isEmpty()) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, VALIDATION_FAILED, String.join("; ", errors));
    }
  }
}
