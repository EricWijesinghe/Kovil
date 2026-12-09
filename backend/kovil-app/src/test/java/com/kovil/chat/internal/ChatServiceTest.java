package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatDtos.OpenThreadRequest;
import com.kovil.chat.api.ChatDtos.ThreadView;
import com.kovil.shared.web.ApiException;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ChatServiceTest {

  private static final UUID THREAD = UUID.randomUUID();
  private static final long BUYER = 10L;
  private static final long SELLER = 20L;

  private ChatRepository repo;
  private TranslationApi translations;
  private ChatService service;

  @BeforeEach
  void setUp() {
    repo = mock(ChatRepository.class);
    translations = mock(TranslationApi.class);
    service = new ChatService(repo, mock(ApplicationEventPublisher.class), translations);
    when(repo.findThread(THREAD)).thenReturn(Optional.of(new ChatThread(THREAD, BUYER, SELLER)));
    when(repo.insertMessage(any(), eq(THREAD), anyLong(), anyString(), any()))
        .thenReturn(Instant.parse("2026-12-09T00:00:00Z"));
  }

  @Test
  void buyerMessageIsTranslatedToKorean() {
    when(translations.translate("Is it restocked?", "ko"))
        .thenReturn(new TranslationResult("재입고 되었나요?", Outcome.TRANSLATED));

    MessageView sent = service.send(BUYER, THREAD, "Is it restocked?");

    assertThat(sent.translatedBody()).isEqualTo("재입고 되었나요?");
    verify(repo)
        .insertMessage(any(), eq(THREAD), eq(BUYER), eq("Is it restocked?"), eq("재입고 되었나요?"));
  }

  @Test
  void sellerMessageIsTranslatedToEnglish() {
    when(translations.translate("재입고 됐어요", "en"))
        .thenReturn(new TranslationResult("It is restocked", Outcome.CACHED));

    assertThat(service.send(SELLER, THREAD, "재입고 됐어요").translatedBody())
        .isEqualTo("It is restocked");
  }

  @Test
  void failedOrUnchangedTranslationStoresNoCopy() {
    when(translations.translate(anyString(), anyString()))
        .thenReturn(new TranslationResult("hi", Outcome.FALLBACK_ORIGINAL));
    assertThat(service.send(BUYER, THREAD, "hi").translatedBody()).isNull();

    when(translations.translate(anyString(), anyString()))
        .thenReturn(new TranslationResult("hi", Outcome.UNCHANGED));
    assertThat(service.send(BUYER, THREAD, "hi").translatedBody()).isNull();
  }

  @Test
  void oversizeTextIsSentUntranslated() {
    when(translations.translate(anyString(), anyString()))
        .thenThrow(new TranslationInputException("too long"));

    assertThat(service.send(BUYER, THREAD, "long text").translatedBody()).isNull();
  }

  @Test
  void openThreadUsesSellerOfTheProductAndItsInternalId() {
    UUID product = UUID.randomUUID();
    when(repo.productByPublicId(product))
        .thenReturn(Optional.of(new ChatRepository.ProductRef(77L, SELLER)));
    when(repo.openThread(any(), eq(BUYER), eq(SELLER), eq(77L), any()))
        .thenReturn(new ChatRepository.OpenResult(THREAD, true));
    when(repo.findView(THREAD, BUYER))
        .thenReturn(
            Optional.of(new ThreadView(THREAD, BUYER, SELLER, "shop", null, null, null, null, 0)));

    assertThat(service.openThread(BUYER, new OpenThreadRequest(product, null)).id())
        .isEqualTo(THREAD);
    verify(repo).openThread(any(), eq(BUYER), eq(SELLER), eq(77L), any());
  }

  @Test
  void openThreadRejectsUnknownProduct() {
    UUID product = UUID.randomUUID();
    when(repo.productByPublicId(product)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.openThread(BUYER, new OpenThreadRequest(product, null)))
        .isInstanceOf(ApiException.class);
  }
}
