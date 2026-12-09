package com.kovil.notify.internal;

import com.kovil.chat.api.ChatEvents.AdminJoined;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Tells the seller by AlimTalk that a Kovil admin joined their chat (S-30). */
@Component
class AdminJoinedChatListener {

  private final NotifyApi notify;

  AdminJoinedChatListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void on(AdminJoined event) {
    notify.enqueue(
        event.sellerId(),
        NotifyCategory.SERVICE,
        TemplateKey.ADMIN_JOINED_CHAT,
        Map.of("threadId", event.threadId().toString()));
  }
}
