package com.kovil.support.api;

import com.kovil.shared.security.Actor;
import com.kovil.support.api.SupportDtos.CreateTicketRequest;
import com.kovil.support.api.SupportDtos.MessageView;
import com.kovil.support.api.SupportDtos.ReplyRequest;
import com.kovil.support.api.SupportDtos.TicketDetail;
import com.kovil.support.api.SupportDtos.TicketSummary;
import com.kovil.support.internal.SupportService;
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

/** Customer side of support. Every lookup is scoped to the caller's own tickets. */
@RestController
@RequestMapping("/v1/support/tickets")
public class SupportController {

  private final SupportService service;

  public SupportController(SupportService service) {
    this.service = service;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + SupportPermissions.TICKET_WRITE + "')")
  public TicketDetail open(
      Authentication authentication, @Valid @RequestBody CreateTicketRequest request) {
    return service.open(Actor.from(authentication).userId(), request);
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + SupportPermissions.TICKET_READ + "')")
  public List<TicketSummary> list(
      Authentication authentication,
      @RequestParam(name = "limit", required = false) Integer limit) {
    return service.list(Actor.from(authentication).userId(), limit);
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAuthority('" + SupportPermissions.TICKET_READ + "')")
  public TicketDetail get(Authentication authentication, @PathVariable("id") UUID id) {
    return service.get(Actor.from(authentication).userId(), id);
  }

  @PostMapping("/{id}/messages")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + SupportPermissions.TICKET_WRITE + "')")
  public MessageView reply(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody ReplyRequest request) {
    return service.reply(Actor.from(authentication).userId(), id, request);
  }
}
