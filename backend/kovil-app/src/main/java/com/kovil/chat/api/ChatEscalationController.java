package com.kovil.chat.api;

import com.kovil.chat.internal.ReplyDeadlineService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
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
}
