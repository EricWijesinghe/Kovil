package com.kovil.chat.internal;

import com.kovil.chat.api.BusinessCalendar;
import com.kovil.chat.api.BusinessHours;
import com.kovil.chat.api.ChatEscalationView;
import com.kovil.chat.api.ChatEvents.MessageSent;
import com.kovil.chat.api.ChatEvents.ResponseDelayed;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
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
  private final ApplicationEventPublisher events;
  private final long responseBusinessHours;

  ReplyDeadlineService(
      ReplyDeadlineRepository repo,
      BusinessCalendar calendar,
      ApplicationEventPublisher events,
      @Value("${kovil.chat.deadline.response-business-hours:24}") long responseBusinessHours) {
    this.repo = repo;
    this.calendar = calendar;
    this.events = events;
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
    List<ReplyDeadlineRepository.Breach> breaches = repo.markBreached(now);
    for (ReplyDeadlineRepository.Breach breach : breaches) {
      events.publishEvent(
          new ResponseDelayed(breach.threadId(), breach.sellerId(), breach.dueAt()));
    }
    return breaches.size();
  }

  @Transactional(readOnly = true)
  public List<ChatEscalationView> escalations() {
    return repo.escalations(ESCALATION_LIMIT);
  }
}
