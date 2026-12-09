package com.kovil.chat.api;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.internal.ChatService;
import com.kovil.chat.internal.ReplyDeadlineService;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff chat oversight: the overdue-reply queue (C-34) and read-only history of any thread or order
 * for join and claim mediation (A-15, A-16). Staff never post into a buyer's thread from here.
 */
@RestController
@RequestMapping("/v1/admin/chat")
public class ChatEscalationController {

  private static final String READ = "hasAuthority('" + ChatPermissions.ESCALATION_READ + "')";

  private final ReplyDeadlineService service;
  private final ChatService chat;

  public ChatEscalationController(ReplyDeadlineService service, ChatService chat) {
    this.service = service;
    this.chat = chat;
  }

  /** Admin queue of chat threads escalated after a missed 24-business-hour seller reply. */
  @GetMapping("/escalations")
  @PreAuthorize(READ)
  public List<ChatEscalationView> list() {
    return service.escalations();
  }

  /** Join view of one thread: messages with the original text kept next to the translation. */
  @GetMapping("/escalations/{threadId}/messages")
  @PreAuthorize(READ)
  public List<MessageView> threadMessages(
      @PathVariable("threadId") UUID threadId,
      @RequestParam(name = "lang", required = false) String lang) {
    return chat.adminMessages(threadId, lang);
  }

  /** Claim history: every thread on the order, same translation rule as the join view. */
  @GetMapping("/orders/{orderId}/messages")
  @PreAuthorize(READ)
  public List<MessageView> orderMessages(
      @PathVariable("orderId") UUID orderId,
      @RequestParam(name = "lang", required = false) String lang) {
    return chat.adminMessagesForOrder(orderId, lang);
  }
}
