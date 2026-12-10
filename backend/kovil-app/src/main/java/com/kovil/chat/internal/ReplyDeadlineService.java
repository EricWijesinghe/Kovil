package com.kovil.chat.internal;

import com.kovil.chat.api.BusinessCalendar;
import com.kovil.chat.api.BusinessHours;
import com.kovil.chat.api.ChatEscalationView;
import com.kovil.chat.api.ChatEvents.MessageSent;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seller reply clock. A buyer message starts it, a seller message stops it, and a breach marks the
 * thread delayed so it appears in the admin escalation queue.
 */
@Service
public class ReplyDeadlineService {

  static final int ESCALATION_LIMIT = 50;

  private final ReplyDeadlineRepository repo;
  private final BusinessCalendar calendar;
  private final long responseBusinessHours;
  private final NotifyApi notify;

  ReplyDeadlineService(
      ReplyDeadlineRepository repo,
      BusinessCalendar calendar,
      @Value("${kovil.chat.deadline.response-business-hours:24}") long responseBusinessHours,
      NotifyApi notify) {
    this.repo = repo;
    this.calendar = calendar;
    this.responseBusinessHours = responseBusinessHours;
    this.notify = notify;
  }

  /** Runs inside the sending transaction, so the clock and the message commit together. */
  @EventListener
  void onMessageSent(MessageSent event) {
    Instant dueAt = BusinessHours.addBusinessHours(event.sentAt(), responseBusinessHours, calendar);
    repo.applyMessage(event.threadId(), event.senderId(), dueAt);
  }

  /** Scheduled sweep. Marks breaches and tells each buyer. Returns the number newly delayed. */
  @Transactional
  public int escalateBreaches(Instant now) {
    List<Long> buyers = repo.markBreached(now);
    buyers.forEach(
        buyerId ->
            notify.enqueue(buyerId, NotifyCategory.SERVICE, TemplateKey.CHAT_ESCALATED, Map.of()));
    return buyers.size();
  }

  @Transactional(readOnly = true)
  public List<ChatEscalationView> escalations() {
    return repo.escalations(ESCALATION_LIMIT);
  }
}
