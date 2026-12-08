package com.kovil.chat.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically escalates chat threads whose seller reply deadline has passed. */
@Component
class ReplyDeadlineJob {

  private final ReplyDeadlineService service;
  private final Clock clock;

  ReplyDeadlineJob(ReplyDeadlineService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @HeartbeatJob("chat-reply-deadline")
  @Scheduled(fixedDelayString = "${kovil.chat.deadline.scan-interval:PT5M}")
  void escalate() {
    service.escalateBreaches(clock.instant());
  }
}
