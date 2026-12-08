package com.kovil.chat.internal;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;

/**
 * Shows the other party's messages in the viewer's locale. The viewer's own messages stay as
 * written.
 */
final class ChatMessageLocalizer {

  private ChatMessageLocalizer() {}

  static MessageView localize(
      MessageView message, long viewerId, TranslationApi translation, String locale) {
    if (message.senderId() == viewerId) {
      return message;
    }
    // Fallback returns the original text with outcome FALLBACK_ORIGINAL, so translated stays false.
    TranslationResult result = translation.translate(message.originalBody(), locale);
    boolean translated =
        result.outcome() == Outcome.TRANSLATED || result.outcome() == Outcome.CACHED;
    return new MessageView(
        message.id(),
        message.threadId(),
        message.senderId(),
        result.text(),
        message.originalBody(),
        translated,
        message.createdAt());
  }
}
