package com.kovil.chat.api;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.internal.ReplyDeadlineService;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin queue of chat threads escalated after a missed 24-business-hour seller reply. */
@RestController
@RequestMapping("/v1/admin/chat/escalations")
public class ChatEscalationController {

  private final ReplyDeadlineService service;

  public ChatEscalationController(ReplyDeadlineService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + ChatPermissions.ESCALATION_READ + "')")
  public List<ChatEscalationView> list() {
    return service.escalations();
  }

  /** Staff join: messages of one escalated thread. Non-escalated threads answer 404. */
  @GetMapping("/{threadId}/messages")
  @PreAuthorize("hasAuthority('" + ChatPermissions.ESCALATION_READ + "')")
  public List<MessageView> messages(@PathVariable UUID threadId) {
    return service.escalationMessages(threadId);
  }
}
