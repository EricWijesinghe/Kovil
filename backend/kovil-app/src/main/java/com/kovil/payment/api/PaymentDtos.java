package com.kovil.payment.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class PaymentDtos {

  private PaymentDtos() {}

  /** Amount is echoed by the client and checked against the stored intent. Never trusted alone. */
  public record ConfirmRequest(
      @NotBlank @Size(max = 200) String paymentKey, @NotNull UUID orderId, @Positive long amount) {}

  public record ConfirmResult(
      UUID orderId,
      String status,
      UUID paymentId,
      long amountKrw,
      String method,
      Instant approvedAt,
      VirtualAccount virtualAccount) {}
}
