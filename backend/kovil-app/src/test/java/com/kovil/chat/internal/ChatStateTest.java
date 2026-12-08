package com.kovil.chat.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kovil.shared.web.ApiException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ChatStateTest {

  private static final ChatThread THREAD = new ChatThread(UUID.randomUUID(), 10L, 20L);

  @Test
  void onlyBuyerAndSellerAreParticipants() {
    assertTrue(THREAD.includes(10L));
    assertTrue(THREAD.includes(20L));
    assertFalse(THREAD.includes(30L));
  }

  @Test
  void counterpartIsTheOtherParty() {
    assertEquals(20L, THREAD.counterpartOf(10L));
    assertEquals(10L, THREAD.counterpartOf(20L));
  }

  @Test
  void bodyIsTrimmed() {
    assertEquals("hi there", ChatMessageBody.normalize("  hi there \n"));
  }

  @Test
  void blankOrNullBodyIsRejected() {
    assertThrows(ApiException.class, () -> ChatMessageBody.normalize("   "));
    assertThrows(ApiException.class, () -> ChatMessageBody.normalize(null));
  }

  @Test
  void bodyOverLimitIsRejected() {
    String atLimit = "a".repeat(2000);
    assertEquals(2000, ChatMessageBody.normalize(atLimit).length());
    assertThrows(ApiException.class, () -> ChatMessageBody.normalize(atLimit + "a"));
  }
}
