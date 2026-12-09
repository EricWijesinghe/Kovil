package com.kovil.chat.internal;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatDtos.OpenThreadRequest;
import com.kovil.chat.api.ChatDtos.ThreadView;
import com.kovil.chat.api.ChatEvents.MessageSent;
import com.kovil.chat.api.ChatEvents.ThreadOpened;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationResult;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Buyer-seller threads. Every lookup is scoped to the caller's own threads; foreign ids are
 * NOT_FOUND.
 */
@Service
public class ChatService {

  static final int THREAD_LIMIT = 50;
  static final int MESSAGE_LIMIT = 100;

  /**
   * Sellers read Korean, buyers read English: each message gets a copy in the other side's
   * language.
   */
  static final String BUYER_TO_SELLER_LOCALE = "ko";

  static final String SELLER_TO_BUYER_LOCALE = "en";

  private final ChatRepository repo;
  private final ApplicationEventPublisher events;
  private final TranslationApi translations;

  ChatService(ChatRepository repo, ApplicationEventPublisher events, TranslationApi translations) {
    this.repo = repo;
    this.events = events;
    this.translations = translations;
  }

  public List<ThreadView> listThreads(long userId) {
    return repo.listThreads(userId, THREAD_LIMIT);
  }

  @Transactional
  public ThreadView openThread(long buyerId, OpenThreadRequest request) {
    ChatRepository.ProductRef product =
        repo.productByPublicId(request.productId()).orElseThrow(ChatService::notFound);
    long sellerId = product.sellerId();
    if (sellerId == buyerId) {
      throw notFound();
    }
    if (request.orderId() != null && !repo.orderOwnedBy(request.orderId(), buyerId)) {
      throw notFound();
    }
    ChatRepository.OpenResult result =
        repo.openThread(Ids.newUuidV7(), buyerId, sellerId, product.id(), request.orderId());
    if (result.inserted()) {
      events.publishEvent(new ThreadOpened(result.threadId(), buyerId, sellerId));
    }
    return repo.findView(result.threadId(), buyerId).orElseThrow(ChatService::notFound);
  }

  public List<MessageView> listMessages(long userId, UUID threadId) {
    requireParticipant(userId, threadId);
    return repo.listMessages(threadId, MESSAGE_LIMIT);
  }

  @Transactional
  public MessageView send(long senderId, UUID threadId, String rawBody) {
    ChatThread thread = requireParticipant(senderId, threadId);
    String body = ChatMessageBody.normalize(rawBody);
    String translated = translatedCopy(senderId, thread, body);
    UUID messageId = Ids.newUuidV7();
    Instant sentAt = repo.insertMessage(messageId, threadId, senderId, body, translated);
    events.publishEvent(
        new MessageSent(threadId, messageId, senderId, thread.counterpartOf(senderId), sentAt));
    return new MessageView(messageId, threadId, senderId, body, translated, sentAt);
  }

  /**
   * Copy in the other party's language, or null when the vendor is off or failed (the reader then
   * sees the original). Oversize text is never translated, so it is shown as written.
   */
  private String translatedCopy(long senderId, ChatThread thread, String body) {
    String target = senderId == thread.buyerId() ? BUYER_TO_SELLER_LOCALE : SELLER_TO_BUYER_LOCALE;
    try {
      TranslationResult result = translations.translate(body, target);
      boolean usable =
          result.outcome() == TranslationResult.Outcome.TRANSLATED
              || result.outcome() == TranslationResult.Outcome.CACHED;
      return usable && !result.text().equals(body) ? result.text() : null;
    } catch (TranslationInputException oversize) {
      return null;
    }
  }

  @Transactional
  public void markRead(long userId, UUID threadId) {
    requireParticipant(userId, threadId);
    repo.markRead(threadId, userId);
  }

  private ChatThread requireParticipant(long userId, UUID threadId) {
    return repo.findThread(threadId)
        .filter(thread -> thread.includes(userId))
        .orElseThrow(ChatService::notFound);
  }

  private static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }
}
