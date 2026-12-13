package com.kovil.chat.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.chat.api.ChatDtos.ChatPhotoView;
import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatDtos.OpenThreadRequest;
import com.kovil.chat.api.ChatDtos.ThreadView;
import com.kovil.chat.api.ChatEvents.MessageSent;
import com.kovil.chat.api.ChatEvents.ThreadOpened;
import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationResult;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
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
  static final String DEFAULT_LOCALE = "en";

  /** Real user ids are positive, so a staff reader never counts as a message sender. */
  static final long STAFF_READER_ID = 0L;

  /** ADR-029: the 21 app locales. Chat text is translated for any of them. */
  static final String ADMIN_REPLY_ACTION = "CHAT_ADMIN_REPLY";

  static final Set<String> READER_LOCALES =
      Set.of(
          "en", "ko", "ne", "bn", "si", "ru", "uz", "ur", "hi", "zh-Hans", "vi", "th", "id", "tl",
          "km", "my", "mn", "ja", "kk", "ky", "ar");

  private final ChatRepository repo;
  private final ApplicationEventPublisher events;
  private final MediaApi media;
  private final TranslationApi translations;
  private final AuditWriter audit;

  ChatService(
      ChatRepository repo,
      ApplicationEventPublisher events,
      MediaApi media,
      TranslationApi translations,
      AuditWriter audit) {
    this.repo = repo;
    this.events = events;
    this.media = media;
    this.translations = translations;
    this.audit = audit;
  }

  /** C-32: the newest-message preview is translated for the reader, like the bubbles. */
  public List<ThreadView> listThreads(long userId, String lang) {
    String locale = readerLocale(lang);
    return repo.listThreads(userId, THREAD_LIMIT).stream()
        .map(thread -> withPreview(thread, userId, locale))
        .toList();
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
        repo.openThread(Ids.newUuidV7(), buyerId, sellerId, request.productId(), request.orderId());
    if (result.inserted()) {
      events.publishEvent(new ThreadOpened(result.threadId(), buyerId, sellerId));
    }
    return repo.findView(result.threadId(), buyerId)
        .map(thread -> withPreview(thread, buyerId, DEFAULT_LOCALE))
        .orElseThrow(ChatService::notFound);
  }

  /** C-32: the seller's text comes back translated for {@code lang}, with the original kept. */
  public List<MessageView> listMessages(long userId, UUID threadId, String lang) {
    requireParticipant(userId, threadId);
    return readAs(userId, threadId, lang);
  }

  /**
   * A-15/A-16 staff view: any thread, no membership check. Text is translated for {@code lang} with
   * the original kept, the same as a participant sees it.
   */
  @Transactional(readOnly = true)
  public List<MessageView> adminMessages(UUID threadId, String lang) {
    repo.findThread(threadId).orElseThrow(ChatService::notFound);
    return readAs(STAFF_READER_ID, threadId, lang);
  }

  /** Staff view of every thread on an order (claim history), oldest message first. */
  @Transactional(readOnly = true)
  public List<MessageView> adminMessagesForOrder(UUID orderId, String lang) {
    return repo.threadIdsForOrder(orderId).stream()
        .flatMap(threadId -> readAs(STAFF_READER_ID, threadId, lang).stream())
        .sorted(Comparator.comparing(MessageView::createdAt))
        .toList();
  }

  private List<MessageView> readAs(long readerId, UUID threadId, String lang) {
    String locale = readerLocale(lang);
    List<MessageView> rows = repo.listMessages(threadId, MESSAGE_LIMIT);
    Map<UUID, List<ChatPhotoView>> photos =
        photosByMessage(rows.stream().map(MessageView::id).toList());
    return rows.stream().map(row -> readerView(row, readerId, locale, photos)).toList();
  }

  /** C-33: text, up to five CHAT photos, or both. Photos must be the sender's READY uploads. */
  @Transactional
  public MessageView send(long senderId, UUID threadId, String rawBody, List<UUID> rawPhotoIds) {
    ChatThread thread = requireParticipant(senderId, threadId);
    return post(thread, senderId, senderId, rawBody, rawPhotoIds);
  }

  /**
   * S-04 seller inbox: only threads where the store is the seller. A staff member acting for the
   * store never sees the owner's own buyer threads.
   */
  public List<ThreadView> listSellerThreads(long sellerId, String lang) {
    String locale = readerLocale(lang);
    return repo.listSellerThreads(sellerId, THREAD_LIMIT).stream()
        .map(thread -> withPreview(thread, sellerId, locale))
        .toList();
  }

  public List<MessageView> listSellerMessages(long sellerId, UUID threadId, String lang) {
    requireSellerThread(sellerId, threadId);
    return readAs(sellerId, threadId, lang);
  }

  /**
   * S-04: a reply in the store's name. {@code uploaderId} is the caller (owner or staff) whose
   * READY uploads the photos must be; the message is sent as the store.
   */
  @Transactional
  public MessageView sendAsSeller(
      long sellerId, long uploaderId, UUID threadId, String rawBody, List<UUID> rawPhotoIds) {
    ChatThread thread = requireSellerThread(sellerId, threadId);
    return post(thread, sellerId, uploaderId, rawBody, rawPhotoIds);
  }

  @Transactional
  public void markSellerRead(long sellerId, UUID threadId) {
    requireSellerThread(sellerId, threadId);
    repo.markRead(threadId, sellerId);
  }

  private MessageView post(
      ChatThread thread, long senderId, long uploaderId, String rawBody, List<UUID> rawPhotoIds) {
    UUID threadId = thread.id();
    List<UUID> photoIds = rawPhotoIds == null ? List.of() : rawPhotoIds;
    String body = ChatMessageBody.normalize(rawBody, !photoIds.isEmpty());
    if (!photoIds.isEmpty()) {
      media.requireReadyOwned(uploaderId, MediaPurpose.CHAT, photoIds);
    }
    UUID messageId = Ids.newUuidV7();
    Instant sentAt = repo.insertMessage(messageId, threadId, senderId, body, false);
    repo.insertPhotos(messageId, photoIds);
    events.publishEvent(
        new MessageSent(threadId, messageId, senderId, thread.counterpartOf(senderId), sentAt));
    return new MessageView(
        messageId, threadId, senderId, body, null, photoViews(photoIds), sentAt, false);
  }

  /** C-34: the admin sees the raw thread (no translation) once the sweep escalated it. */
  @Transactional(readOnly = true)
  public List<MessageView> listEscalatedMessages(UUID threadId) {
    requireEscalated(threadId);
    List<MessageView> rows = repo.listMessages(threadId, MESSAGE_LIMIT);
    Map<UUID, List<ChatPhotoView>> photos =
        photosByMessage(rows.stream().map(MessageView::id).toList());
    return rows.stream()
        .map(
            row ->
                new MessageView(
                    row.id(),
                    row.threadId(),
                    row.senderId(),
                    row.body(),
                    null,
                    photos.getOrDefault(row.id(), List.of()),
                    row.createdAt(),
                    row.fromAdmin()))
        .toList();
  }

  /**
   * C-34 admin reply in an escalated thread, shown as the black admin bubble. No MessageSent event:
   * the reply clock tracks seller replies only. Audited with the message (A-16).
   */
  @Transactional
  public MessageView adminReply(Actor actor, UUID threadId, String rawBody) {
    requireEscalated(threadId);
    String body = ChatMessageBody.normalize(rawBody, false);
    UUID messageId = Ids.newUuidV7();
    Instant sentAt = repo.insertMessage(messageId, threadId, actor.userId(), body, true);
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            ADMIN_REPLY_ACTION,
            "chat_thread",
            threadId.toString(),
            null,
            null,
            "{\"messageId\":\"" + messageId + "\"}"));
    return new MessageView(
        messageId, threadId, actor.userId(), body, null, List.of(), sentAt, true);
  }

  private void requireEscalated(UUID threadId) {
    if (!repo.isDelayed(threadId)) {
      throw notFound();
    }
  }

  /** Photos per message with signed URLs; one media lookup for the whole page. */
  private Map<UUID, List<ChatPhotoView>> photosByMessage(List<UUID> messageIds) {
    Map<UUID, List<UUID>> mediaIds = repo.photoIds(messageIds);
    Map<UUID, String> urls =
        media.signedUrls(
            MediaPurpose.CHAT, mediaIds.values().stream().flatMap(List::stream).toList());
    return mediaIds.entrySet().stream()
        .collect(Collectors.toMap(Map.Entry::getKey, e -> toViews(e.getValue(), urls)));
  }

  private List<ChatPhotoView> photoViews(List<UUID> mediaIds) {
    return toViews(mediaIds, media.signedUrls(MediaPurpose.CHAT, mediaIds));
  }

  private static List<ChatPhotoView> toViews(List<UUID> mediaIds, Map<UUID, String> urls) {
    return mediaIds.stream().map(id -> new ChatPhotoView(id, urls.get(id))).toList();
  }

  private static String readerLocale(String lang) {
    return READER_LOCALES.contains(lang) ? lang : DEFAULT_LOCALE;
  }

  /** Translation is best effort: a provider failure or no-op keeps the original text. */
  private MessageView readerView(
      MessageView row, long readerId, String locale, Map<UUID, List<ChatPhotoView>> photos) {
    List<ChatPhotoView> rowPhotos = photos.getOrDefault(row.id(), List.of());
    // A staff reply never shows the staff member's id to a participant (KOVIL 고객센터 label only).
    long shownSender =
        row.fromAdmin() && readerId != STAFF_READER_ID ? STAFF_READER_ID : row.senderId();
    if (row.senderId() == readerId || row.body().isEmpty()) {
      return new MessageView(
          row.id(),
          row.threadId(),
          shownSender,
          row.body(),
          null,
          rowPhotos,
          row.createdAt(),
          row.fromAdmin());
    }
    String shown = translatedOrOriginal(row.body(), locale);
    boolean translated = !shown.equals(row.body());
    return new MessageView(
        row.id(),
        row.threadId(),
        shownSender,
        translated ? shown : row.body(),
        translated ? row.body() : null,
        rowPhotos,
        row.createdAt(),
        row.fromAdmin());
  }

  private ThreadView withPreview(ThreadView thread, long readerId, String locale) {
    String last = thread.lastMessage();
    if (last == null || last.isEmpty() || thread.lastMessageSenderId() == readerId) {
      return thread;
    }
    return new ThreadView(
        thread.id(),
        thread.buyerId(),
        thread.sellerId(),
        thread.productId(),
        thread.orderId(),
        thread.lastMessageAt(),
        thread.unreadCount(),
        thread.delayedAt(),
        thread.counterpartName(),
        translatedOrOriginal(last, locale),
        thread.lastMessageSenderId());
  }

  private String translatedOrOriginal(String body, String locale) {
    TranslationResult result = translations.translate(body, locale);
    boolean translated =
        result.outcome() == TranslationResult.Outcome.TRANSLATED
            || result.outcome() == TranslationResult.Outcome.CACHED;
    return translated ? result.text() : body;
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

  private ChatThread requireSellerThread(long sellerId, UUID threadId) {
    return repo.findThread(threadId)
        .filter(thread -> thread.sellerId() == sellerId)
        .orElseThrow(ChatService::notFound);
  }

  private static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }
}
