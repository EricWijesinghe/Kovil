package com.kovil.support.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Request and response bodies of the support endpoints. */
public final class SupportDtos {

  public static final int MAX_BODY = 4000;
  public static final int MAX_SUBJECT = 200;
  public static final int MAX_ATTACHMENTS = 5;

  private SupportDtos() {}

  /**
   * Opening a ticket. orderId is required for ORDER, productId for PRODUCT, neither for GENERAL.
   */
  public record CreateTicketRequest(
      @NotNull SupportSource source,
      @NotNull SupportCategory category,
      @NotBlank @Size(max = MAX_SUBJECT) String subject,
      @NotBlank @Size(max = MAX_BODY) String body,
      UUID orderId,
      UUID productId,
      @Size(max = MAX_ATTACHMENTS) List<@NotBlank String> attachmentKeys) {}

  public record ReplyRequest(
      @NotBlank @Size(max = MAX_BODY) String body,
      @Size(max = MAX_ATTACHMENTS) List<@NotBlank String> attachmentKeys) {}

  public record StatusUpdate(@NotNull SupportStatus status) {}

  /** Null assigneeId unassigns the ticket. */
  public record AssignRequest(UUID assigneeId) {}

  public record TicketSummary(
      UUID id,
      SupportSource source,
      SupportCategory category,
      String subject,
      SupportStatus status,
      UUID orderId,
      UUID productId,
      Instant firstResponseDueAt,
      Instant resolutionDueAt,
      Instant firstRespondedAt,
      Instant resolvedAt,
      Instant createdAt,
      Instant updatedAt) {}

  /** Staff view adds the requester and assignee public ids and the 24-business-hour flag. */
  public record AdminTicketSummary(
      TicketSummary ticket, UUID requesterId, UUID assigneeId, boolean overdue) {}

  public record MessageView(
      UUID id,
      SupportAuthorSide authorSide,
      String body,
      List<String> attachmentKeys,
      Instant createdAt) {}

  public record TicketDetail(TicketSummary ticket, List<MessageView> messages) {}

  public record AdminTicketDetail(AdminTicketSummary ticket, List<MessageView> messages) {}
}
