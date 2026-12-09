package com.kovil.notify.internal;

import com.kovil.chat.api.ChatEvents.AdminJoinedChat;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Tells the seller a Kovil admin joined their chat thread (SERVICE notice, AlimTalk when approved).
 */
@Component
class AdminJoinedChatListener {

  private final NotifyApi notify;

  AdminJoinedChatListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void on(AdminJoinedChat event) {
    notify.enqueue(
        event.sellerId(),
        NotifyCategory.SERVICE,
        TemplateKey.SELLER_ADMIN_JOINED,
        Map.of("threadId", event.threadId().toString()));
  }
}
