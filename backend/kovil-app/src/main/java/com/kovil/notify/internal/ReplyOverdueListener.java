package com.kovil.notify.internal;

import com.kovil.chat.api.ChatEvents.ReplyDeadlineBreached;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Tells the seller a buyer's chat went past the 24-business-hour reply window (SERVICE notice). */
@Component
class ReplyOverdueListener {

  private final NotifyApi notify;

  ReplyOverdueListener(NotifyApi notify) {
    this.notify = notify;
  }

  @ApplicationModuleListener
  void on(ReplyDeadlineBreached event) {
    notify.enqueue(
        event.sellerId(),
        NotifyCategory.SERVICE,
        TemplateKey.SELLER_REPLY_OVERDUE,
        Map.of("threadId", event.threadId().toString()));
  }
}
