package com.kovil.notice.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.notice.api.NoticeAudience;
import com.kovil.notice.api.NoticeDtos.NewNotice;
import com.kovil.notice.api.NoticeDtos.NoticeItem;
import com.kovil.notice.api.NoticeDtos.NoticeView;
import com.kovil.notice.api.NoticeDtos.TranslationPreview;
import com.kovil.notice.api.NoticeDtos.TranslationRequest;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationResult;
import com.kovil.user.api.UserAccounts;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Notice publishing (A-23). Consumer text is translated to English at publish time. */
@Service
public class NoticeService {

  static final int LIST_LIMIT = 50;
  static final String ENGLISH = "en";
  static final String ACTION_PUBLISH = "NOTICE_PUBLISH";
  static final String TARGET_TYPE = "notice";

  private final NoticeRepository repo;
  private final TranslationApi translation;
  private final NotifyApi notify;
  private final UserAccounts accounts;
  private final AuditWriter audit;

  public NoticeService(
      NoticeRepository repo,
      TranslationApi translation,
      NotifyApi notify,
      UserAccounts accounts,
      AuditWriter audit) {
    this.repo = repo;
    this.translation = translation;
    this.notify = notify;
    this.accounts = accounts;
    this.audit = audit;
  }

  @Transactional
  public UUID publish(Actor actor, NewNotice request) {
    String titleEn = null;
    String bodyEn = null;
    if (request.audience() == NoticeAudience.CONSUMER) {
      titleEn = translatedOrNull(request.title());
      bodyEn = translatedOrNull(request.body());
    }
    UUID publicId = Ids.newUuidV7();
    repo.insert(
        publicId,
        request.audience(),
        request.title(),
        request.body(),
        titleEn,
        bodyEn,
        actor.userId());
    if (request.audience() == NoticeAudience.SELLER) {
      notifySellers(request.title());
    }
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            ACTION_PUBLISH,
            TARGET_TYPE,
            publicId.toString(),
            null,
            null,
            "{\"audience\":\"" + request.audience().name() + "\"}"));
    return publicId;
  }

  /** Console list. Null audience returns both audiences. */
  @Transactional(readOnly = true)
  public List<NoticeView> list(NoticeAudience audience) {
    return repo.list(audience, LIST_LIMIT).stream()
        .map(
            r ->
                new NoticeView(
                    r.id(),
                    r.audience(),
                    r.titleKo(),
                    r.bodyKo(),
                    r.titleEn(),
                    r.bodyEn(),
                    r.publishedAt()))
        .toList();
  }

  /** Public or seller feed in the reader's language. */
  @Transactional(readOnly = true)
  public List<NoticeItem> feed(NoticeAudience audience, String locale) {
    return repo.list(audience, LIST_LIMIT).stream()
        .map(
            r ->
                new NoticeItem(
                    r.id(),
                    NoticeLanguage.pick(locale, r.titleKo(), r.titleEn()),
                    NoticeLanguage.pick(locale, r.bodyKo(), r.bodyEn()),
                    r.publishedAt()))
        .toList();
  }

  /** Translation preview shown in the editor before publishing. Nothing is stored. */
  public TranslationPreview preview(TranslationRequest request) {
    Optional<String> title = translatedValue(request.title());
    Optional<String> body = translatedValue(request.body());
    boolean translated = title.isPresent() && body.isPresent();
    return new TranslationPreview(
        title.orElse(request.title()), body.orElse(request.body()), translated);
  }

  private void notifySellers(String title) {
    for (long sellerId : accounts.idsHolding(Role.SELLER)) {
      notify.enqueue(
          sellerId, NotifyCategory.SERVICE, TemplateKey.SELLER_NOTICE, Map.of("title", title));
    }
  }

  private String translatedOrNull(String text) {
    return translatedValue(text).orElse(null);
  }

  /**
   * Empty when the vendor is down or input is rejected: the original text is kept, never mixed in.
   */
  private Optional<String> translatedValue(String text) {
    try {
      TranslationResult result = translation.translate(text, ENGLISH);
      if (result.outcome() == TranslationResult.Outcome.FALLBACK_ORIGINAL) {
        return Optional.empty();
      }
      return Optional.ofNullable(result.text());
    } catch (TranslationInputException e) {
      return Optional.empty();
    }
  }
}
