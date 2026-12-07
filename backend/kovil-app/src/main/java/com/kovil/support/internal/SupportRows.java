package com.kovil.support.internal;

import com.kovil.support.api.SupportAuthorSide;
import com.kovil.support.api.SupportCategory;
import com.kovil.support.api.SupportSource;
import com.kovil.support.api.SupportStatus;
import java.time.Instant;
import java.util.UUID;

/** Database rows of the support tables. Public ids come from joins; internal ids stay internal. */
final class SupportRows {

  private SupportRows() {}

  record TicketRow(
      UUID id,
      long requesterId,
      UUID requesterPublicId,
      SupportSource source,
      SupportCategory category,
      String subject,
      UUID orderId,
      UUID productPublicId,
      SupportStatus status,
      Long assigneeId,
      UUID assigneePublicId,
      Instant firstResponseDueAt,
      Instant resolutionDueAt,
      Instant firstRespondedAt,
      Instant resolvedAt,
      Instant createdAt,
      Instant updatedAt) {}

  record MessageRow(
      UUID id, UUID ticketId, SupportAuthorSide authorSide, String body, Instant createdAt) {}

  record AttachmentRow(UUID messageId, String objectKey) {}
}
