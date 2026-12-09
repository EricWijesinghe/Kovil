package com.kovil.chat.internal;

import com.kovil.chat.api.BusinessCalendar;
import com.kovil.chat.api.BusinessHours;
import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatEscalationView;
import com.kovil.chat.api.ChatEvents.MessageSent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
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
  static final int ESCALATION_MESSAGE_LIMIT = 100;

  private final ReplyDeadlineRepository repo;
  private final ChatRepository chat;
  private final BusinessCalendar calendar;
  private final long responseBusinessHours;

  ReplyDeadlineService(
      ReplyDeadlineRepository repo,
      ChatRepository chat,
      BusinessCalendar calendar,
      @Value("${kovil.chat.deadline.response-business-hours:24}") long responseBusinessHours) {
    this.repo = repo;
    this.chat = chat;
    this.calendar = calendar;
    this.responseBusinessHours = responseBusinessHours;
  }

  /** Runs inside the sending transaction, so the clock and the message commit together. */
  @EventListener
  void onMessageSent(MessageSent event) {
    Instant dueAt = BusinessHours.addBusinessHours(event.sentAt(), responseBusinessHours, calendar);
    repo.applyMessage(event.threadId(), event.senderId(), dueAt);
  }

  /** Scheduled sweep. Returns the number of threads newly marked delayed. */
  @Transactional
  public int escalateBreaches(Instant now) {
    return repo.markBreached(now);
  }

  @Transactional(readOnly = true)
  public List<ChatEscalationView> escalations() {
    return repo.escalations(ESCALATION_LIMIT);
  }

  /**
   * Staff join on an escalated thread only. Other threads are not readable here, so the admin path
   * cannot browse buyer conversations that were never escalated.
   */
  @Transactional(readOnly = true)
  public List<MessageView> escalationMessages(UUID threadId) {
    if (!repo.isEscalated(threadId)) {
      throw ReplyDeadlineErrors.notEscalated();
    }
    return chat.listMessages(threadId, ESCALATION_MESSAGE_LIMIT);
  }
}
