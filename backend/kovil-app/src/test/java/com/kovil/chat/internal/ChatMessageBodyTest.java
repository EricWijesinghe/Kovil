package com.kovil.chat.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.kovil.chat.api.ChatDtos;
import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class ChatMessageBodyTest {

  @Test
  void rejectsNullBlankAndWhitespaceOnlyTextWithoutPhotos() {
    assertThrows(ApiException.class, () -> ChatMessageBody.normalize(null, false));
    assertThrows(ApiException.class, () -> ChatMessageBody.normalize("", false));
    assertThrows(ApiException.class, () -> ChatMessageBody.normalize("   \n\t ", false));
  }

  @Test
  void allowsBlankTextWhenPhotosAreAttached() {
    assertEquals("", ChatMessageBody.normalize("  ", true));
  }

  @Test
  void stripsSurroundingWhitespace() {
    assertEquals("Restock soon.", ChatMessageBody.normalize("  Restock soon.  ", false));
  }

  @Test
  void rejectsBodyOverTheCapAndAcceptsExactlyTheCap() {
    String atCap = "a".repeat(ChatDtos.MAX_BODY_LENGTH);
    assertEquals(atCap, ChatMessageBody.normalize(atCap, false));
    assertThrows(ApiException.class, () -> ChatMessageBody.normalize(atCap + "a", false));
  }
}
