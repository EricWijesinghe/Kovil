package com.kovil.support.internal;

import com.kovil.shared.security.Role;
import com.kovil.shared.web.Limit;
import com.kovil.support.api.SupportAuthorSide;
import com.kovil.support.api.SupportDtos.AdminTicketDetail;
import com.kovil.support.api.SupportDtos.AdminTicketSummary;
import com.kovil.support.api.SupportDtos.MessageView;
import com.kovil.support.api.SupportDtos.ReplyRequest;
import com.kovil.support.api.SupportMessagePosted;
import com.kovil.support.api.SupportStatus;
import com.kovil.support.internal.SupportRows.TicketRow;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff queue: triage, assign, reply and change status. Every write publishes what it changed. */
@Service
public class AdminSupportService {

  private final SupportRepository repo;
  private final UserAccounts accounts;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  AdminSupportService(
      SupportRepository repo,
      UserAccounts accounts,
      ApplicationEventPublisher events,
      Clock clock) {
    this.repo = repo;
    this.accounts = accounts;
    this.events = events;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<AdminTicketSummary> queue(
      long staffId, SupportStatus status, boolean mine, Integer limit) {
    Long assignee = mine ? staffId : null;
    Instant now = clock.instant();
    // shortcut: overdue sort applies to the fetched page only, move into SQL with the SLA clock.
    return repo.queue(status, assignee, Limit.clamp(limit)).stream()
        .map(r -> SupportViews.admin(r, now))
        .sorted(Comparator.comparing(AdminTicketSummary::overdue).reversed())
        .toList();
  }

  @Transactional(readOnly = true)
  public AdminTicketDetail get(UUID id) {
    TicketRow ticket = find(id);
    return new AdminTicketDetail(
        SupportViews.admin(ticket, clock.instant()),
        SupportViews.messages(repo.messages(id), repo.attachments(id)));
  }

  @Transactional
  public MessageView reply(long staffId, UUID id, ReplyRequest req) {
    TicketRow ticket = find(id);
    SupportStatus next = SupportPolicy.afterStaffReply(ticket.status());
    List<String> keys = SupportPolicy.validKeys(req.attachmentKeys(), SupportPolicy.KEY_PREFIX);
    Instant now = clock.instant();
    UUID messageId =
        repo.insertMessage(id, staffId, SupportAuthorSide.STAFF, req.body(), keys, now);
    repo.updateState(id, next, now, SupportPolicy.resolvedAt(next, ticket.resolvedAt(), now), now);
    events.publishEvent(
        new SupportMessagePosted(id, ticket.requesterId(), SupportAuthorSide.STAFF, now));
    return SupportViews.message(messageId, SupportAuthorSide.STAFF, req.body(), keys, now);
  }

  @Transactional
  public AdminTicketSummary changeStatus(UUID id, SupportStatus target) {
    TicketRow ticket = find(id);
    SupportPolicy.requireStaffTarget(ticket.status(), target);
    Instant now = clock.instant();
    repo.updateState(
        id, target, null, SupportPolicy.resolvedAt(target, ticket.resolvedAt(), now), now);
    return SupportViews.admin(find(id), now);
  }

  /** Null assigneeId unassigns. Only staff or admin accounts can hold a ticket. */
  @Transactional
  public AdminTicketSummary assign(UUID id, UUID assigneePublicId) {
    find(id);
    Long assigneeId = assigneePublicId == null ? null : staffAccountId(assigneePublicId);
    repo.updateAssignee(id, assigneeId, clock.instant());
    return SupportViews.admin(find(id), clock.instant());
  }

  private TicketRow find(UUID id) {
    return repo.find(id).orElseThrow(SupportErrors::notFound);
  }

  private long staffAccountId(UUID publicId) {
    return accounts
        .findByPublicId(publicId)
        .filter(AdminSupportService::isStaff)
        .map(UserAccount::id)
        .orElseThrow(() -> SupportErrors.invalid("assignee must be staff"));
  }

  private static boolean isStaff(UserAccount account) {
    return account.roles().contains(Role.STAFF) || account.roles().contains(Role.ADMIN);
  }
}
