package com.kovil.content;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.content.api.NoticeDtos.CustomerNotice;
import com.kovil.content.api.NoticeDtos.NoticeRequest;
import com.kovil.content.api.NoticeDtos.NoticeView;
import com.kovil.content.api.NoticeDtos.TranslationPreview;
import com.kovil.integration.solapi.api.SolapiAlimtalkStatus;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.translation.api.SupportedLocales;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationResult;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin notices: store the Korean text, preview its translation through the translation module. */
@Service
public class NoticeService {

  static final int DEFAULT_LIST = 20;
  static final Set<String> AUDIENCES = Set.of("CONSUMER", "SELLER");

  /** shortcut: per-actor preview budget, tune against the translation provider quota. */
  static final RateRule PREVIEW_RULE =
      new RateRule("notice.translation_preview", 30, Duration.ofHours(1));

  private final NoticeRepository notices;
  private final TranslationApi translation;
  private final AuditWriter audit;
  private final RateLimiter rateLimiter;
  private final SolapiAlimtalkStatus alimtalk;

  public NoticeService(
      NoticeRepository notices,
      TranslationApi translation,
      AuditWriter audit,
      RateLimiter rateLimiter,
      SolapiAlimtalkStatus alimtalk) {
    this.notices = notices;
    this.translation = translation;
    this.audit = audit;
    this.rateLimiter = rateLimiter;
    this.alimtalk = alimtalk;
  }

  @Transactional
  public UUID publish(Actor actor, NoticeRequest request) {
    UUID id = Ids.newUuidV7();
    notices.insert(
        id,
        request.audience(),
        request.title().strip(),
        request.body().strip(),
        request.inboxCopy(),
        actor.userId());
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            "content.notice.publish",
            "admin_notice",
            id.toString(),
            null,
            null,
            "{\"audience\":\""
                + request.audience()
                + "\",\"inboxCopy\":"
                + request.inboxCopy()
                + "}"));
    recordAlimtalk(actor, id);
    return id;
  }

  /**
   * AlimTalk is sent only when SOLAPI is configured. The gateway needs a recipient per message and
   * no recipient source exists yet (fan-out is a gap), so publish records the state and sends
   * nothing. Never fails the publish.
   */
  private void recordAlimtalk(Actor actor, UUID id) {
    String state = alimtalk.configured() ? "CONFIGURED_NO_RECIPIENT_SOURCE" : "DORMANT";
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            "content.notice.alimtalk",
            "admin_notice",
            id.toString(),
            null,
            null,
            "{\"state\":\"" + state + "\"}"));
  }

  @Transactional(readOnly = true)
  public List<NoticeView> list(String audience, Integer limit) {
    if (audience == null || !AUDIENCES.contains(audience)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "Unknown audience");
    }
    return notices.list(audience, limit == null ? DEFAULT_LIST : Math.clamp(limit, 1, 100));
  }

  /** Customer app notice list. Read state is not tracked: the list is the inbox. */
  @Transactional(readOnly = true)
  public List<CustomerNotice> consumerNotices(Integer limit) {
    return notices.consumerNotices(limit == null ? DEFAULT_LIST : Math.clamp(limit, 1, 100));
  }

  @Transactional(readOnly = true)
  public CustomerNotice consumerNotice(UUID id) {
    return notices
        .consumerNotice(id)
        .orElseThrow(
            () -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Notice not found"));
  }

  /**
   * Translates the draft for a preview. Locale must be one of the app locales other than Korean.
   */
  public TranslationPreview preview(Actor actor, String text, String locale) {
    rateLimiter.consume(String.valueOf(actor.userId()), PREVIEW_RULE);
    if (!SupportedLocales.TARGETS.contains(locale)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "Unsupported locale");
    }
    TranslationResult result = translation.translate(text, locale);
    boolean fallback =
        result.outcome() == TranslationResult.Outcome.FALLBACK_ORIGINAL
            || result.outcome() == TranslationResult.Outcome.UNCHANGED;
    return new TranslationPreview(result.text(), fallback);
  }
}
