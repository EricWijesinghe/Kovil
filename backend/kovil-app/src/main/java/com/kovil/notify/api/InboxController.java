package com.kovil.notify.api;

import com.kovil.notify.api.InboxDtos.Page;
import com.kovil.notify.api.InboxDtos.ReadAll;
import com.kovil.notify.api.InboxDtos.UnreadCount;
import com.kovil.notify.internal.InboxService;
import com.kovil.shared.security.Principals;
import com.kovil.user.api.UserAccounts;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Caller's own in-app inbox. Every lookup is scoped to the caller's user id. */
@RestController
@RequestMapping("/v1/me/inbox")
public class InboxController {

  private final UserAccounts accounts;
  private final InboxService inbox;

  public InboxController(UserAccounts accounts, InboxService inbox) {
    this.accounts = accounts;
    this.inbox = inbox;
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public Page list(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(required = false) UUID before,
      @RequestParam(defaultValue = "20") int limit) {
    return inbox.page(accounts.require(Principals.publicId(jwt)).id(), before, limit);
  }

  @GetMapping("/unread-count")
  @PreAuthorize("isAuthenticated()")
  public UnreadCount unreadCount(@AuthenticationPrincipal Jwt jwt) {
    return new UnreadCount(inbox.unreadCount(accounts.require(Principals.publicId(jwt)).id()));
  }

  @PostMapping("/{id}/read")
  @PreAuthorize("isAuthenticated()")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
    inbox.markRead(accounts.require(Principals.publicId(jwt)).id(), id);
  }

  @PostMapping("/read-all")
  @PreAuthorize("isAuthenticated()")
  public ReadAll markAllRead(@AuthenticationPrincipal Jwt jwt) {
    return new ReadAll(inbox.markAllRead(accounts.require(Principals.publicId(jwt)).id()));
  }
}
