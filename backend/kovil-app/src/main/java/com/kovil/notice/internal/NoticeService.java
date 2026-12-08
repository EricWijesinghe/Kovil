package com.kovil.notice.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.notice.api.NoticeDtos.NoticeRequest;
import com.kovil.notice.api.NoticeDtos.NoticeView;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.translation.api.TranslationApi;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publishes notices. Consumer notices are translated to English before they are stored, so a
 * translation outage fails the publish instead of storing a notice members cannot read.
 */
@Service
public class NoticeService {

  static final String CONSUMER = "CONSUMER";
  static final String SELLER = "SELLER";
  static final int RECENT_LIMIT = 50;
  static final String TARGET_LOCALE = "en";

  private final NoticeRepository repo;
  private final TranslationApi translation;
  private final AuditWriter audit;
  private final Clock clock;

  NoticeService(NoticeRepository repo, TranslationApi translation, AuditWriter audit, Clock clock) {
    this.repo = repo;
    this.translation = translation;
    this.audit = audit;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<NoticeView> recent() {
    return repo.recent(RECENT_LIMIT);
  }

  @Transactional
  public NoticeView publish(Actor actor, NoticeRequest req) {
    String audience = req.audience();
    if (!CONSUMER.equals(audience) && !SELLER.equals(audience)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "audience must be CONSUMER or SELLER");
    }
    String titleKo = req.titleKo().trim();
    String bodyKo = req.bodyKo().trim();
    boolean consumer = CONSUMER.equals(audience);
    String titleEn = consumer ? translation.translate(titleKo, TARGET_LOCALE).text() : null;
    String bodyEn = consumer ? translation.translate(bodyKo, TARGET_LOCALE).text() : null;
    UUID id = Ids.newUuidV7();
    Instant now = clock.instant();
    NoticeView draft = new NoticeView(id, audience, titleKo, bodyKo, titleEn, bodyEn, now);
    repo.insert(id, actor.userId(), draft, now);
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            "NOTICE_PUBLISHED",
            "admin_notice",
            id.toString(),
            null,
            null,
            "{\"audience\":\"" + audience + "\"}"));
    return draft;
  }
}
