package com.kovil.chat.api;

import static com.kovil.shared.security.Permissions.SELLER_CS_WRITE;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatDtos.SendMessageRequest;
import com.kovil.chat.api.ChatDtos.ThreadView;
import com.kovil.chat.internal.ChatService;
import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.rbac.api.SellerStaffGuards;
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
 * S-04 seller chat inbox: the store's buyer threads, for the owner (SELLER role) or staff holding
 * seller:cs:write. Replies are sent in the store's name; foreign threads are 404.
 */
@RestController
@RequestMapping("/v1/seller/chat/threads")
public class SellerChatController {

  private static final String CS = "hasRole('SELLER') or " + SellerStaffGuards.CS;

  private final ChatService service;
  private final SellerAccessGuard guard;

  public SellerChatController(ChatService service, SellerAccessGuard guard) {
    this.service = service;
    this.guard = guard;
  }

  @GetMapping
  @PreAuthorize(CS)
  public List<ThreadView> listThreads(
      Authentication authentication, @RequestParam(name = "lang", required = false) String lang) {
    return service.listSellerThreads(guard.actingSeller(authentication, SELLER_CS_WRITE), lang);
  }

  @GetMapping("/{threadId}/messages")
  @PreAuthorize(CS)
  public List<MessageView> listMessages(
      Authentication authentication,
      @PathVariable("threadId") UUID threadId,
      @RequestParam(name = "lang", required = false) String lang) {
    return service.listSellerMessages(
        guard.actingSeller(authentication, SELLER_CS_WRITE), threadId, lang);
  }

  @PostMapping("/{threadId}/messages")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(CS)
  public MessageView send(
      Authentication authentication,
      @PathVariable("threadId") UUID threadId,
      @Valid @RequestBody SendMessageRequest request) {
    return service.sendAsSeller(
        guard.actingSeller(authentication, SELLER_CS_WRITE),
        Actor.from(authentication).userId(),
        threadId,
        request.body(),
        request.photoIds());
  }

  @PostMapping("/{threadId}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(CS)
  public void markRead(Authentication authentication, @PathVariable("threadId") UUID threadId) {
    service.markSellerRead(guard.actingSeller(authentication, SELLER_CS_WRITE), threadId);
  }
}
