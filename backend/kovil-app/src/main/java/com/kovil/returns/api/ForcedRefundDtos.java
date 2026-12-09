package com.kovil.returns.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Request and response bodies of the discretionary (forced) refund endpoints. */
public final class ForcedRefundDtos {

  private ForcedRefundDtos() {}

  public record ForcedRefundRequest(
      @Positive long amountKrw, @NotBlank @Size(max = 500) String reason) {}

  public record DecisionRequest(@NotBlank @Size(max = 500) String reason) {}

  /** {@code requestedBy} and {@code decidedBy} are staff user ids; buyer ids are not exposed. */
  public record ForcedRefundView(
      UUID id,
      UUID returnId,
      UUID orderId,
      long amountKrw,
      String reason,
      String status,
      long requestedBy,
      Instant requestedAt,
      Long decidedBy,
      Instant decidedAt,
      String decisionReason) {}
}
