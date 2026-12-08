package com.kovil.chat.internal;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatDtos.OpenThreadRequest;
import com.kovil.chat.api.ChatDtos.ThreadView;
import com.kovil.chat.api.ChatEvents.MessageSent;
import com.kovil.chat.api.ChatEvents.ThreadOpened;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Buyer-seller threads. Every lookup is scoped to the caller's own threads; foreign ids are NOT_FOUND. */
@Service
public class ChatService {

  static final int THREAD_LIMIT = 50;
  static final int MESSAGE_LIMIT = 100;

  private final ChatRepository repo;
  private final ApplicationEventPublisher events;

  ChatService(ChatRepository repo, ApplicationEventPublisher events) {
    this.repo = repo;
    this.events = events;
  }

  public List<ThreadView> listThreads(long userId) {
    return repo.listThreads(userId, THREAD_LIMIT);
  }

  @Transactional
  public ThreadView openThread(long buyerId, OpenThreadRequest request) {
    long sellerId = request.sellerId();
    if (sellerId == buyerId || !repo.isSeller(sellerId)) {
      throw notFound();
    }
    if (request.productId() != null && !repo.productOwnedBy(request.productId(), sellerId)) {
      throw notFound();
    }
    if (request.orderId() != null && !repo.orderOwnedBy(request.orderId(), buyerId)) {
      throw notFound();
    }
    ChatRepository.OpenResult result =
        repo.openThread(
            Ids.newUuidV7(), buyerId, sellerId, request.productId(), request.orderId());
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
    UUID messageId = Ids.newUuidV7();
    Instant sentAt = repo.insertMessage(messageId, threadId, senderId, body);
    events.publishEvent(
        new MessageSent(threadId, messageId, senderId, thread.counterpartOf(senderId), sentAt));
    return new MessageView(messageId, threadId, senderId, body, sentAt);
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
