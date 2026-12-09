package com.kovil.chat.api;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatDtos.SendMessageRequest;
import com.kovil.chat.internal.ChatService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Kovil admin joins a buyer-seller thread (S-30) and replies in it. */
@RestController
@RequestMapping("/v1/admin/chat/threads/{threadId}")
public class ChatAdminController {

  private final ChatService service;

  public ChatAdminController(ChatService service) {
    this.service = service;
  }

  @PostMapping("/join")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("hasAuthority('" + ChatPermissions.ADMIN_WRITE + "')")
  public void join(Authentication authentication, @PathVariable("threadId") UUID threadId) {
    service.adminJoin(Actor.from(authentication).userId(), threadId);
  }

  @PostMapping("/messages")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + ChatPermissions.ADMIN_WRITE + "')")
  public MessageView send(
      Authentication authentication,
      @PathVariable("threadId") UUID threadId,
      @Valid @RequestBody SendMessageRequest request) {
    return service.sendAsAdmin(Actor.from(authentication).userId(), threadId, request.body());
  }
}
