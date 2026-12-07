package com.kovil.support.api;

import com.kovil.shared.security.Actor;
import com.kovil.support.api.SupportDtos.AdminTicketDetail;
import com.kovil.support.api.SupportDtos.AdminTicketSummary;
import com.kovil.support.api.SupportDtos.AssignRequest;
import com.kovil.support.api.SupportDtos.MessageView;
import com.kovil.support.api.SupportDtos.ReplyRequest;
import com.kovil.support.api.SupportDtos.StatusUpdate;
import com.kovil.support.internal.AdminSupportService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff support queue. Read needs admin:support:read, every change needs admin:support:write. */
@RestController
@RequestMapping("/v1/admin/support/tickets")
public class AdminSupportController {

  private static final String READ = "hasAuthority('" + SupportPermissions.ADMIN_READ + "')";
  private static final String WRITE = "hasAuthority('" + SupportPermissions.ADMIN_WRITE + "')";

  private final AdminSupportService service;

  public AdminSupportController(AdminSupportService service) {
    this.service = service;
  }

  /** Queue view. mine=true narrows to tickets assigned to the caller. */
  @GetMapping
  @PreAuthorize(READ)
  public List<AdminTicketSummary> queue(
      Authentication authentication,
      @RequestParam(name = "status", required = false) SupportStatus status,
      @RequestParam(name = "mine", defaultValue = "false") boolean mine,
      @RequestParam(name = "limit", required = false) Integer limit) {
    return service.queue(Actor.from(authentication).userId(), status, mine, limit);
  }

  @GetMapping("/{id}")
  @PreAuthorize(READ)
  public AdminTicketDetail get(@PathVariable("id") UUID id) {
    return service.get(id);
  }

  @PostMapping("/{id}/messages")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(WRITE)
  public MessageView reply(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody ReplyRequest request) {
    return service.reply(Actor.from(authentication).userId(), id, request);
  }

  @PatchMapping("/{id}/status")
  @PreAuthorize(WRITE)
  public AdminTicketSummary status(
      @PathVariable("id") UUID id, @Valid @RequestBody StatusUpdate body) {
    return service.changeStatus(id, body.status());
  }

  @PutMapping("/{id}/assignee")
  @PreAuthorize(WRITE)
  public AdminTicketSummary assign(
      @PathVariable("id") UUID id, @Valid @RequestBody AssignRequest body) {
    return service.assign(id, body.assigneeId());
  }
}
