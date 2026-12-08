package com.kovil.chat.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ChatMessageLocalizerTest {

  private static final long BUYER = 10L;
  private static final long SELLER = 20L;

  private static MessageView message(long senderId, String body) {
    return new MessageView(
        UUID.randomUUID(), UUID.randomUUID(), senderId, body, body, false, Instant.EPOCH);
  }

  private static TranslationApi returning(String text, Outcome outcome) {
    return (source, locale) -> new TranslationResult(text, outcome);
  }

  @Test
  void otherPartyMessageIsTranslatedAndKeepsOriginal() {
    MessageView seller = message(SELLER, "안녕하세요");

    MessageView shown =
        ChatMessageLocalizer.localize(seller, BUYER, returning("Hello", Outcome.TRANSLATED), "en");

    assertEquals("Hello", shown.body());
    assertEquals("안녕하세요", shown.originalBody());
    assertTrue(shown.translated());
    assertEquals(seller.id(), shown.id());
  }

  @Test
  void cachedTranslationIsMarkedTranslated() {
    MessageView shown =
        ChatMessageLocalizer.localize(
            message(SELLER, "안녕"), BUYER, returning("Hi", Outcome.CACHED), "en");

    assertTrue(shown.translated());
    assertEquals("Hi", shown.body());
  }

  @Test
  void fallbackShowsOriginalAndIsNotMarkedTranslated() {
    MessageView seller = message(SELLER, "안녕");

    MessageView shown =
        ChatMessageLocalizer.localize(
            seller, BUYER, returning("안녕", Outcome.FALLBACK_ORIGINAL), "en");

    assertEquals("안녕", shown.body());
    assertFalse(shown.translated());
  }

  @Test
  void ownMessageIsReturnedUntouched() {
    MessageView own = message(BUYER, "Is it in stock?");

    MessageView shown =
        ChatMessageLocalizer.localize(
            own,
            BUYER,
            (s, l) -> {
              throw new AssertionError("own messages must not be sent to translation");
            },
            "ko");

    assertSame(own, shown);
  }
}
