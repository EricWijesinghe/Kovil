package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/**
 * S-25: buyer messages reach the seller in Korean; seller replies reach the buyer in their locale.
 */
class ChatTranslationTest {

  private static final long BUYER = 10L;
  private static final long SELLER = 20L;

  private final ChatRepository repo = mock(ChatRepository.class);
  private final TranslationApi translation = mock(TranslationApi.class);
  private final ChatService service =
      new ChatService(repo, mock(ApplicationEventPublisher.class), translation);
  private final UUID threadId = UUID.randomUUID();

  @Test
  void buyerMessageIsStoredWithKoreanTranslation() {
    stubThread();
    when(translation.translate("Is it restocked?", "ko"))
        .thenReturn(new TranslationResult("재입고 되나요?", Outcome.TRANSLATED));

    MessageView view = service.send(BUYER, threadId, "Is it restocked?");

    verify(repo)
        .insertMessage(
            any(), eq(threadId), eq(BUYER), eq("Is it restocked?"), eq("재입고 되나요?"), eq("ko"));
    assertThat(view.translatedBody()).isEqualTo("재입고 되나요?");
    assertThat(view.translatedLocale()).isEqualTo("ko");
    assertThat(view.body()).isEqualTo("Is it restocked?");
  }

  @Test
  void sellerReplyIsTranslatedIntoBuyerLocale() {
    stubThread();
    when(repo.locale(BUYER)).thenReturn(Optional.of("en"));
    when(translation.translate("12월 12일 재입고예요.", "en"))
        .thenReturn(new TranslationResult("Restocks on Dec 12.", Outcome.TRANSLATED));

    MessageView view = service.send(SELLER, threadId, "12월 12일 재입고예요.");

    assertThat(view.translatedBody()).isEqualTo("Restocks on Dec 12.");
    assertThat(view.translatedLocale()).isEqualTo("en");
  }

  @Test
  void providerFallbackStoresNoTranslation() {
    stubThread();
    when(translation.translate(anyString(), anyString()))
        .thenReturn(new TranslationResult("Hi", Outcome.FALLBACK_ORIGINAL));

    MessageView view = service.send(BUYER, threadId, "Hi");

    verify(repo).insertMessage(any(), eq(threadId), eq(BUYER), eq("Hi"), eq(null), eq(null));
    assertThat(view.translatedBody()).isNull();
    assertThat(view.translatedLocale()).isNull();
  }

  @Test
  void unsupportedBuyerLocaleFallsBackToEnglish() {
    assertThat(ChatService.translationTarget(false, "vi")).contains("en");
    assertThat(ChatService.translationTarget(false, null)).contains("en");
    assertThat(ChatService.translationTarget(false, "ko")).contains("ko");
    assertThat(ChatService.translationTarget(true, "en")).contains("ko");
  }

  private void stubThread() {
    when(repo.findThread(threadId))
        .thenReturn(Optional.of(new ChatThread(threadId, BUYER, SELLER)));
  }
}
