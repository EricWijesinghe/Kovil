package com.kovil.notice.internal;

import com.kovil.notice.api.NoticeDtos;
import com.kovil.notice.api.NoticeDtos.NewNotice;
import com.kovil.notice.api.NoticeDtos.NoticeView;
import com.kovil.notify.api.InboxApi;
import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.InboxPost;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Publishes consumer and seller notices and fans them out to the in-app inbox. */
@Service
public class NoticeService {

  static final int LIST_LIMIT = 50;
  static final int INBOX_BODY_MAX = 1000;

  private final NoticeRepository repo;
  private final InboxApi inbox;
  private final NotifyApi notify;
  private final TranslationApi translation;

  NoticeService(
      NoticeRepository repo, InboxApi inbox, NotifyApi notify, TranslationApi translation) {
    this.repo = repo;
    this.inbox = inbox;
    this.notify = notify;
    this.translation = translation;
  }

  public List<NoticeView> list(String audience) {
    return repo.list(audience, LIST_LIMIT);
  }

  /**
   * Stores and publishes a notice. Seller notices also go out through NotifyApi (AlimTalk or SMS
   * fallback). shortcut: fan-out runs synchronously in the publish transaction; move it to a
   * batched job once active users pass about 10k.
   */
  @Transactional
  public UUID publish(long actorId, NewNotice request) {
    String audience = request.audience();
    UUID id = repo.insert(actorId, audience, request.title(), request.body(), request.inApp());
    List<Long> recipients =
        NoticeDtos.SELLER.equals(audience) ? repo.sellerRecipients() : repo.consumerRecipients();
    String snippet = request.body().substring(0, Math.min(request.body().length(), INBOX_BODY_MAX));
    for (long userId : recipients) {
      if (request.inApp()) {
        inbox.post(new InboxPost(userId, InboxKind.NOTICE, request.title(), snippet, null));
      }
      if (NoticeDtos.SELLER.equals(audience)) {
        notify.enqueue(
            userId,
            NotifyCategory.SERVICE,
            TemplateKey.SELLER_NOTICE,
            Map.of("title", request.title()));
      }
    }
    return id;
  }

  /** Preview of a notice in another language. The translation API only supports en and ko. */
  public String translatePreview(String text, String locale) {
    try {
      return translation.translate(text, locale).text();
    } catch (TranslationInputException e) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "Unsupported locale");
    }
  }
}
