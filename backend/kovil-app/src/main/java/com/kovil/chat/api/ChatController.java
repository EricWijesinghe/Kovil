package com.kovil.chat.api;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatDtos.OpenThreadRequest;
import com.kovil.chat.api.ChatDtos.SendMessageRequest;
import com.kovil.chat.api.ChatDtos.ThreadView;
import com.kovil.chat.internal.ChatService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Buyer and seller chat threads. Access is by thread membership, not by role. */
@RestController
public class ChatController {

  private final ChatService service;

  public ChatController(ChatService service) {
    this.service = service;
  }

  @GetMapping("/v1/chat/threads")
  @PreAuthorize("hasAuthority('" + ChatPermissions.READ + "')")
  public List<ThreadView> listThreads(
      Authentication authentication, @RequestParam(name = "lang", required = false) String lang) {
    return service.listThreads(Actor.from(authentication).userId(), lang);
  }

  @PostMapping("/v1/chat/threads")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + ChatPermissions.WRITE + "')")
  public ThreadView openThread(
      Authentication authentication, @Valid @RequestBody OpenThreadRequest request) {
    return service.openThread(Actor.from(authentication).userId(), request);
  }

  @GetMapping("/v1/chat/threads/{threadId}/messages")
  @PreAuthorize("hasAuthority('" + ChatPermissions.READ + "')")
  public List<MessageView> listMessages(
      Authentication authentication,
      @PathVariable("threadId") UUID threadId,
      @RequestParam(name = "lang", required = false) String lang) {
    return service.listMessages(Actor.from(authentication).userId(), threadId, lang);
  }

  @PostMapping("/v1/chat/threads/{threadId}/messages")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + ChatPermissions.WRITE + "')")
  public MessageView send(
      Authentication authentication,
      @PathVariable("threadId") UUID threadId,
      @Valid @RequestBody SendMessageRequest request) {
    return service.send(
        Actor.from(authentication).userId(), threadId, request.body(), request.photoIds());
  }

  @PostMapping("/v1/chat/threads/{threadId}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("hasAuthority('" + ChatPermissions.READ + "')")
  public void markRead(Authentication authentication, @PathVariable("threadId") UUID threadId) {
    service.markRead(Actor.from(authentication).userId(), threadId);
  }
}
