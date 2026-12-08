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
import java.time.Instant;
import java.util.List;
import java.util.Set;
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
  static final Set<String> VIEWER_LOCALES = Set.of("en", "ko");

  private final ChatRepository repo;
  private final ApplicationEventPublisher events;
  private final TranslationApi translation;

  ChatService(ChatRepository repo, ApplicationEventPublisher events, TranslationApi translation) {
    this.repo = repo;
    this.events = events;
    this.translation = translation;
  }

  public List<ThreadView> listThreads(long userId) {
    return repo.listThreads(userId, THREAD_LIMIT);
  }

  @Transactional
  public ThreadView openThread(long buyerId, OpenThreadRequest request) {
    ChatRepository.ProductRef product =
        request.productId() == null
            ? null
            : repo.productByPublicId(request.productId()).orElseThrow(ChatService::notFound);
    long sellerId = resolveSeller(request, product);
    if (sellerId == buyerId || !repo.isSeller(sellerId)) {
      throw notFound();
    }
    if (request.orderId() != null && !repo.orderOwnedBy(request.orderId(), buyerId)) {
      throw notFound();
    }
    Long productId = product == null ? null : product.id();
    ChatRepository.OpenResult result =
        repo.openThread(Ids.newUuidV7(), buyerId, sellerId, productId, request.orderId());
    if (result.inserted()) {
      events.publishEvent(new ThreadOpened(result.threadId(), buyerId, sellerId));
    }
    return repo.findView(result.threadId(), buyerId).orElseThrow(ChatService::notFound);
  }

  /**
   * A product fixes the seller, so a product-only request (from the product page) needs no seller
   * id.
   */
  private static long resolveSeller(OpenThreadRequest request, ChatRepository.ProductRef product) {
    if (product == null) {
      if (request.sellerId() == null) {
        throw notFound();
      }
      return request.sellerId();
    }
    if (request.sellerId() != null && request.sellerId() != product.sellerId()) {
      throw notFound();
    }
    return product.sellerId();
  }

  public List<MessageView> listMessages(long userId, UUID threadId, String locale) {
    if (!VIEWER_LOCALES.contains(locale)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Unsupported locale");
    }
    requireParticipant(userId, threadId);
    // shortcut: translates each uncached message per request, bounded by MESSAGE_LIMIT; add
    // paging-level caching when threads grow.
    return repo.listMessages(threadId, MESSAGE_LIMIT).stream()
        .map(m -> ChatMessageLocalizer.localize(m, userId, translation, locale))
        .toList();
  }

  @Transactional
  public MessageView send(long senderId, UUID threadId, String rawBody) {
    ChatThread thread = requireParticipant(senderId, threadId);
    String body = ChatMessageBody.normalize(rawBody);
    UUID messageId = Ids.newUuidV7();
    Instant sentAt = repo.insertMessage(messageId, threadId, senderId, body);
    events.publishEvent(
        new MessageSent(threadId, messageId, senderId, thread.counterpartOf(senderId), sentAt));
    return new MessageView(messageId, threadId, senderId, body, body, false, sentAt);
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
