package com.kovil.support.internal;

import com.kovil.shared.id.Ids;
import com.kovil.shared.web.Limit;
import com.kovil.support.api.SupportAuthorSide;
import com.kovil.support.api.SupportDtos.CreateTicketRequest;
import com.kovil.support.api.SupportDtos.MessageView;
import com.kovil.support.api.SupportDtos.ReplyRequest;
import com.kovil.support.api.SupportDtos.TicketDetail;
import com.kovil.support.api.SupportDtos.TicketSummary;
import com.kovil.support.api.SupportMessagePosted;
import com.kovil.support.api.SupportSource;
import com.kovil.support.api.SupportStatus;
import com.kovil.support.internal.SupportRows.TicketRow;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Customer tickets: open, list, read and reply. Ownership is checked on every lookup. */
@Service
public class SupportService {

  private final SupportRepository repo;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  SupportService(SupportRepository repo, ApplicationEventPublisher events, Clock clock) {
    this.repo = repo;
    this.events = events;
    this.clock = clock;
  }

  @Transactional
  public TicketDetail open(long userId, CreateTicketRequest req) {
    UUID orderId = resolveOrder(userId, req);
    Long productId = resolveProduct(req);
    List<String> keys =
        SupportPolicy.validKeys(req.attachmentKeys(), SupportPolicy.customerPrefix(userId));
    Instant now = clock.instant();
    SupportSla sla = SupportSla.forCategory(req.category());
    UUID id = Ids.newUuidV7();
    repo.insertTicket(
        id,
        userId,
        req.source(),
        req.category(),
        req.subject(),
        orderId,
        productId,
        sla.firstResponseDue(now),
        sla.resolutionDue(now),
        now);
    repo.insertMessage(id, userId, SupportAuthorSide.CUSTOMER, req.body(), keys, now);
    return detail(id, userId);
  }

  @Transactional(readOnly = true)
  public List<TicketSummary> list(long userId, Integer limit) {
    return repo.listForRequester(userId, Limit.clamp(limit)).stream()
        .map(SupportViews::summary)
        .toList();
  }

  @Transactional(readOnly = true)
  public TicketDetail get(long userId, UUID id) {
    return detail(id, userId);
  }

  @Transactional
  public MessageView reply(long userId, UUID id, ReplyRequest req) {
    TicketRow ticket = repo.findForRequester(id, userId).orElseThrow(SupportErrors::notFound);
    SupportStatus next = SupportPolicy.afterCustomerReply(ticket.status());
    List<String> keys =
        SupportPolicy.validKeys(req.attachmentKeys(), SupportPolicy.customerPrefix(userId));
    Instant now = clock.instant();
    UUID messageId =
        repo.insertMessage(id, userId, SupportAuthorSide.CUSTOMER, req.body(), keys, now);
    repo.updateState(id, next, null, SupportPolicy.resolvedAt(next, ticket.resolvedAt(), now), now);
    if (ticket.assigneeId() != null) {
      events.publishEvent(
          new SupportMessagePosted(id, ticket.assigneeId(), SupportAuthorSide.CUSTOMER, now));
    }
    return SupportViews.message(messageId, SupportAuthorSide.CUSTOMER, req.body(), keys, now);
  }

  private TicketDetail detail(UUID id, long userId) {
    TicketRow ticket = repo.findForRequester(id, userId).orElseThrow(SupportErrors::notFound);
    return new TicketDetail(
        SupportViews.summary(ticket),
        SupportViews.messages(repo.messages(id), repo.attachments(id)));
  }

  /** ORDER tickets need an order the caller bought. Other sources must not carry an order. */
  private UUID resolveOrder(long userId, CreateTicketRequest req) {
    boolean needed = req.source() == SupportSource.ORDER;
    checkRef(needed, req.orderId(), "orderId");
    if (!needed) {
      SupportPolicy.checkSellerNoResponse(req.category(), req.source(), null);
      return null;
    }
    String status =
        repo.ownedOrderStatus(userId, req.orderId()).orElseThrow(SupportErrors::notFound);
    SupportPolicy.checkSellerNoResponse(req.category(), req.source(), status);
    return req.orderId();
  }

  private Long resolveProduct(CreateTicketRequest req) {
    boolean needed = req.source() == SupportSource.PRODUCT;
    checkRef(needed, req.productId(), "productId");
    if (!needed) {
      return null;
    }
    return repo.productIdByPublicId(req.productId())
        .orElseThrow(() -> SupportErrors.invalid("product unknown"));
  }

  private static void checkRef(boolean needed, Object value, String name) {
    if (needed && value == null) {
      throw SupportErrors.invalid(name + " is required for this source");
    }
    if (!needed && value != null) {
      throw SupportErrors.invalid(name + " is not valid for this source");
    }
  }
}
