package com.kovil.support.internal;

import com.kovil.support.api.SupportAuthorSide;
import com.kovil.support.api.SupportDtos.AdminTicketSummary;
import com.kovil.support.api.SupportDtos.MessageView;
import com.kovil.support.api.SupportStatus;
import com.kovil.support.api.SupportDtos.TicketSummary;
import com.kovil.support.internal.SupportRows.AttachmentRow;
import com.kovil.support.internal.SupportRows.MessageRow;
import com.kovil.support.internal.SupportRows.TicketRow;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Row to response mapping. Internal ids never leave this package. */
final class SupportViews {

  private SupportViews() {}

  static TicketSummary summary(TicketRow r) {
    return new TicketSummary(
        r.id(),
        r.source(),
        r.category(),
        r.subject(),
        r.status(),
        r.orderId(),
        r.productPublicId(),
        r.firstResponseDueAt(),
        r.resolutionDueAt(),
        r.firstRespondedAt(),
        r.resolvedAt(),
        r.createdAt(),
        r.updatedAt());
  }

  static AdminTicketSummary admin(TicketRow r, Instant now) {
    TicketSummary summary = summary(r);
    boolean open =
        summary.firstRespondedAt() == null
            && r.status() != SupportStatus.RESOLVED
            && r.status() != SupportStatus.CLOSED;
    boolean overdue = open && SupportBusinessHours.overdue(summary.createdAt(), now);
    return new AdminTicketSummary(
        summary, r.requesterPublicId(), r.assigneePublicId(), overdue);
  }

  static List<MessageView> messages(List<MessageRow> rows, List<AttachmentRow> attachments) {
    Map<UUID, List<String>> keys =
        attachments.stream()
            .collect(
                Collectors.groupingBy(
                    AttachmentRow::messageId,
                    LinkedHashMap::new,
                    Collectors.mapping(AttachmentRow::objectKey, Collectors.toList())));
    return rows.stream()
        .map(
            m ->
                message(
                    m.id(),
                    m.authorSide(),
                    m.body(),
                    keys.getOrDefault(m.id(), List.of()),
                    m.createdAt()))
        .toList();
  }

  static MessageView message(
      UUID id, SupportAuthorSide side, String body, List<String> keys, Instant createdAt) {
    return new MessageView(id, side, body, keys, createdAt);
  }
}
