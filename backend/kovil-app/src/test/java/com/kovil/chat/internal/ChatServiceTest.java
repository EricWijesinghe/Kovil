package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.chat.api.ChatDtos;
import com.kovil.chat.api.ChatDtos.ChatPhotoView;
import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ChatServiceTest {

  private static final long BUYER = 10L;
  private static final long SELLER = 20L;
  private static final Instant AT = Instant.parse("2026-12-09T01:00:00Z");
  private static final String KO_TEXT = "블랙은 12월 12일 재입고 예정이에요.";
  private static final String EN_TEXT = "The black one is restocked on Dec 12.";

  private final UUID threadId = UUID.randomUUID();
  private ChatRepository repo;
  private MediaApi media;
  private TranslationApi translations;
  private ChatService service;

  @BeforeEach
  void setUp() {
    repo = mock(ChatRepository.class);
    media = mock(MediaApi.class);
    translations = mock(TranslationApi.class);
    service =
        new ChatService(
            repo,
            mock(ApplicationEventPublisher.class),
            media,
            translations,
            mock(AuditWriter.class));
    when(repo.findThread(threadId))
        .thenReturn(Optional.of(new ChatThread(threadId, BUYER, SELLER)));
    when(repo.insertMessage(any(), any(), anyLong(), any(), anyBoolean())).thenReturn(AT);
  }

  private MessageView sellerReply(String body) {
    return new MessageView(UUID.randomUUID(), threadId, SELLER, body, null, List.of(), AT, false);
  }

  @Test
  void sellerReplyIsTranslatedForBuyerAndOriginalKept() {
    MessageView reply = sellerReply(KO_TEXT);
    when(repo.listMessages(threadId, ChatService.MESSAGE_LIMIT)).thenReturn(List.of(reply));
    when(translations.translate(KO_TEXT, "en"))
        .thenReturn(new TranslationResult(EN_TEXT, Outcome.TRANSLATED));

    MessageView shown = service.listMessages(BUYER, threadId, "en").getFirst();

    assertThat(shown.body()).isEqualTo(EN_TEXT);
    assertThat(shown.originalBody()).isEqualTo(KO_TEXT);
  }

  /**
   * A seller reads buyer English in Korean (spec S-25): translated to ko, the seller's own text is
   * not.
   */
  @Test
  void sellerReadsBuyerMessageInKorean() {
    MessageView fromBuyer =
        new MessageView(UUID.randomUUID(), threadId, BUYER, EN_TEXT, null, List.of(), AT, false);
    when(repo.listMessages(threadId, ChatService.MESSAGE_LIMIT))
        .thenReturn(List.of(fromBuyer, sellerReply(KO_TEXT)));
    when(translations.translate(EN_TEXT, "ko"))
        .thenReturn(new TranslationResult(KO_TEXT, Outcome.TRANSLATED));

    List<MessageView> shown = service.listMessages(SELLER, threadId, "ko");

    assertThat(shown.getFirst().body()).isEqualTo(KO_TEXT);
    assertThat(shown.getFirst().originalBody()).isEqualTo(EN_TEXT);
    assertThat(shown.get(1).originalBody()).isNull();
    verify(translations, never()).translate(KO_TEXT, "ko");
  }

  @Test
  void providerFailureShowsOriginalWithoutOriginalField() {
    MessageView reply = sellerReply(KO_TEXT);
    when(repo.listMessages(threadId, ChatService.MESSAGE_LIMIT)).thenReturn(List.of(reply));
    when(translations.translate(KO_TEXT, "en"))
        .thenReturn(new TranslationResult(KO_TEXT, Outcome.FALLBACK_ORIGINAL));

    MessageView shown = service.listMessages(BUYER, threadId, "en").getFirst();

    assertThat(shown.body()).isEqualTo(KO_TEXT);
    assertThat(shown.originalBody()).isNull();
  }

  @Test
  void staffJoinViewTranslatesWithoutMembership() {
    MessageView reply = sellerReply(KO_TEXT);
    when(repo.listMessages(threadId, ChatService.MESSAGE_LIMIT)).thenReturn(List.of(reply));
    when(translations.translate(KO_TEXT, "en"))
        .thenReturn(new TranslationResult(EN_TEXT, Outcome.TRANSLATED));

    MessageView shown = service.adminMessages(threadId, "en").getFirst();

    assertThat(shown.body()).isEqualTo(EN_TEXT);
    assertThat(shown.originalBody()).isEqualTo(KO_TEXT);
  }

  @Test
  void staffJoinViewOfUnknownThreadIsNotFound() {
    UUID missing = UUID.randomUUID();
    when(repo.findThread(missing)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.adminMessages(missing, "en")).isInstanceOf(ApiException.class);
  }

  @Test
  void staffOrderHistoryReadsEveryThreadOnTheOrder() {
    UUID orderId = UUID.randomUUID();
    when(repo.threadIdsForOrder(orderId)).thenReturn(List.of(threadId));
    when(repo.listMessages(threadId, ChatService.MESSAGE_LIMIT))
        .thenReturn(List.of(sellerReply(EN_TEXT)));
    when(translations.translate(EN_TEXT, "en"))
        .thenReturn(new TranslationResult(EN_TEXT, Outcome.FALLBACK_ORIGINAL));

    assertThat(service.adminMessagesForOrder(orderId, "en")).hasSize(1);
  }

  @Test
  void lastMessagePreviewFromSellerIsTranslated() {
    ChatDtos.ThreadView thread =
        new ChatDtos.ThreadView(
            threadId, BUYER, SELLER, null, null, AT, 1, null, "MIXXO", KO_TEXT, SELLER);
    when(repo.listThreads(BUYER, ChatService.THREAD_LIMIT)).thenReturn(List.of(thread));
    when(translations.translate(KO_TEXT, "en"))
        .thenReturn(new TranslationResult(EN_TEXT, Outcome.TRANSLATED));

    assertThat(service.listThreads(BUYER, "en").getFirst().lastMessage()).isEqualTo(EN_TEXT);
  }

  @Test
  void ownMessagesAreNeverTranslated() {
    MessageView mine =
        new MessageView(
            UUID.randomUUID(), threadId, BUYER, "Is it in stock?", null, List.of(), AT, false);
    when(repo.listMessages(threadId, ChatService.MESSAGE_LIMIT)).thenReturn(List.of(mine));

    MessageView shown = service.listMessages(BUYER, threadId, "en").getFirst();

    assertThat(shown.originalBody()).isNull();
    verify(translations, never()).translate(any(), any());
  }

  @Test
  void unsupportedLocaleFallsBackToEnglish() {
    when(repo.listMessages(threadId, ChatService.MESSAGE_LIMIT))
        .thenReturn(List.of(sellerReply(KO_TEXT)));
    when(translations.translate(KO_TEXT, "en"))
        .thenReturn(new TranslationResult(EN_TEXT, Outcome.TRANSLATED));

    service.listMessages(BUYER, threadId, "fr");

    verify(translations).translate(KO_TEXT, "en");
  }

  @Test
  void photosAreAttachedAfterOwnershipCheck() {
    UUID photo = UUID.randomUUID();

    MessageView sent = service.send(BUYER, threadId, "", List.of(photo));

    assertThat(sent.photos()).extracting(ChatPhotoView::mediaId).containsExactly(photo);
    verify(media).requireReadyOwned(BUYER, MediaPurpose.CHAT, List.of(photo));
    verify(repo).insertPhotos(sent.id(), List.of(photo));
  }

  @Test
  void emptyMessageWithoutPhotosIsRejected() {
    assertThatThrownBy(() -> service.send(BUYER, threadId, "  ", null))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertMessage(any(), any(), anyLong(), any(), anyBoolean());
  }

  @Test
  void foreignPhotoIsRejectedBeforeInsert() {
    UUID photo = UUID.randomUUID();
    org.mockito.Mockito.doThrow(
            new ApiException(
                org.springframework.http.HttpStatus.NOT_FOUND,
                com.kovil.shared.web.ErrorCode.NOT_FOUND,
                "Not found"))
        .when(media)
        .requireReadyOwned(eq(BUYER), eq(MediaPurpose.CHAT), any());

    assertThatThrownBy(() -> service.send(BUYER, threadId, "hi", List.of(photo)))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertMessage(any(), any(), anyLong(), any(), anyBoolean());
  }

  @Test
  void anyAppLocaleIsPassedToTranslation() {
    when(repo.listMessages(threadId, ChatService.MESSAGE_LIMIT))
        .thenReturn(List.of(sellerReply(EN_TEXT)));
    when(translations.translate(EN_TEXT, "ja"))
        .thenReturn(new TranslationResult("黒は12月12日に再入荷します。", Outcome.TRANSLATED));

    MessageView shown = service.listMessages(BUYER, threadId, "ja").getFirst();

    assertThat(shown.body()).isEqualTo("黒は12月12日に再入荷します。");
    verify(translations).translate(EN_TEXT, "ja");
  }

  @Test
  void adminReplyNeedsAnEscalatedThread() {
    when(repo.isDelayed(threadId)).thenReturn(false);

    assertThatThrownBy(
            () ->
                service.adminReply(
                    new Actor(99L, Set.of(Role.ADMIN)), threadId, "Hello from Kovil"))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertMessage(any(), any(), anyLong(), any(), anyBoolean());
  }

  @Test
  void adminReplyIsStoredAsAdminAndShownAsAdmin() {
    when(repo.isDelayed(threadId)).thenReturn(true);

    MessageView sent =
        service.adminReply(
            new Actor(99L, Set.of(Role.ADMIN)), threadId, "  We are looking into it.  ");

    assertThat(sent.fromAdmin()).isTrue();
    assertThat(sent.body()).isEqualTo("We are looking into it.");
    assertThat(sent.senderId()).isEqualTo(99L);
    verify(repo).insertMessage(sent.id(), threadId, 99L, "We are looking into it.", true);
  }

  @Test
  void adminListingIsRawAndNeedsAnEscalatedThread() {
    MessageView row =
        new MessageView(UUID.randomUUID(), threadId, SELLER, KO_TEXT, null, List.of(), AT, false);
    when(repo.isDelayed(threadId)).thenReturn(true);
    when(repo.listMessages(threadId, ChatService.MESSAGE_LIMIT)).thenReturn(List.of(row));

    MessageView shown = service.listEscalatedMessages(threadId).getFirst();

    assertThat(shown.body()).isEqualTo(KO_TEXT);
    assertThat(shown.originalBody()).isNull();
    verify(translations, never()).translate(any(), any());
  }

  @Test
  void productInquiryOpensTheThreadWithTheProductSeller() {
    long product = 501L;
    UUID opened = UUID.randomUUID();
    when(repo.productSeller(product)).thenReturn(Optional.of(SELLER));
    when(repo.isSeller(SELLER)).thenReturn(true);
    when(repo.productOwnedBy(product, SELLER)).thenReturn(true);
    when(repo.openThread(any(), eq(BUYER), eq(SELLER), eq(product), eq(null)))
        .thenReturn(new ChatRepository.OpenResult(opened, true));
    ChatDtos.ThreadView view =
        new ChatDtos.ThreadView(
            opened, BUYER, SELLER, product, null, AT, 0, null, "Shop", null, null);
    when(repo.findView(opened, BUYER)).thenReturn(Optional.of(view));

    ChatDtos.ThreadView result =
        service.openThread(BUYER, new ChatDtos.OpenThreadRequest(null, product, null));

    assertThat(result.sellerId()).isEqualTo(SELLER);
    assertThat(result.productId()).isEqualTo(product);
  }

  @Test
  void productInquiryForAnUnknownProductIsNotFound() {
    when(repo.productSeller(404L)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> service.openThread(BUYER, new ChatDtos.OpenThreadRequest(null, 404L, null)))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).openThread(any(), anyLong(), anyLong(), any(), any());
  }

  @Test
  void openingWithNeitherSellerNorProductIsRejected() {
    assertThatThrownBy(
            () -> service.openThread(BUYER, new ChatDtos.OpenThreadRequest(null, null, null)))
        .isInstanceOf(ApiException.class);
  }
}
