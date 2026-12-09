package com.kovil.chat.api;

import com.kovil.chat.api.ChatDtos.AdminReplyRequest;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin queue of chat threads escalated after a missed 24-business-hour seller reply, and the admin
 * join: read and reply inside an escalated thread only (C-34).
 */
@RestController
@RequestMapping("/v1/admin/chat/escalations")
public class ChatEscalationController {

  private final ReplyDeadlineService service;
  private final ChatService chat;

  public ChatEscalationController(ReplyDeadlineService service, ChatService chat) {
    this.service = service;
    this.chat = chat;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + ChatPermissions.ESCALATION_READ + "')")
  public List<ChatEscalationView> list() {
    return service.escalations();
  }

  @GetMapping("/{threadId}/messages")
  @PreAuthorize("hasAuthority('" + ChatPermissions.ESCALATION_READ + "')")
  public List<MessageView> messages(@PathVariable("threadId") UUID threadId) {
    return chat.listEscalatedMessages(threadId);
  }

  @PostMapping("/{threadId}/messages")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + ChatPermissions.ADMIN_WRITE + "')")
  public MessageView reply(
      Authentication authentication,
      @PathVariable("threadId") UUID threadId,
      @Valid @RequestBody AdminReplyRequest request) {
    return chat.adminReply(Actor.from(authentication).userId(), threadId, request.body());
  }
}
