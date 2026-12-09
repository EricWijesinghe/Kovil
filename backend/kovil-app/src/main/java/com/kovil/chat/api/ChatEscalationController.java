package com.kovil.chat.api;

import com.kovil.chat.api.ChatDtos.AdminMessageRequest;
import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.internal.ChatService;
import com.kovil.chat.internal.ReplyDeadlineService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff chat oversight: the overdue-reply queue (C-34), history of any thread or order for join and
 * claim mediation (A-15, A-16), and the one path for staff to post into a joined thread (S-30).
 * Staff posts are flagged from_admin, shown as Kovil Support in both apps, and audit-logged.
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

  /** Post into the joined thread as Kovil Support; same permission as the join view. */
  @PostMapping("/escalations/{threadId}/messages")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(READ)
  public MessageView post(
      Authentication authentication,
      @PathVariable("threadId") UUID threadId,
      @Valid @RequestBody AdminMessageRequest request) {
    return chat.sendAsAdmin(Actor.from(authentication), threadId, request.body());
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
