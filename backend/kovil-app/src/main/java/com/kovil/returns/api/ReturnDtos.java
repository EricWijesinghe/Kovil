package com.kovil.returns.api;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.payment.api.RefundAccountBody;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Request and response bodies of the returns endpoints. */
public final class ReturnDtos {

  private ReturnDtos() {}

  /** Buyer request. {@code exchangeSkuId} is required for EXCHANGE and rejected otherwise. */
  public record CreateReturnRequest(
      @NotNull UUID orderLineId,
      @NotNull ReturnKind kind,
      @NotNull ReturnReason reasonCode,
      @Size(max = 500) String reasonNote,
      @Min(1) @Max(99) int qty,
      UUID exchangeSkuId,
      @Size(max = 5) List<@NotBlank String> photoKeys,
      /** Required when the order was paid by virtual account (see ReturnQuoteView). */
      @Valid RefundAccountBody refundAccount) {}

  public record ReturnView(
      UUID id,
      UUID orderId,
      UUID sellerOrderId,
      UUID orderLineId,
      ReturnKind kind,
      ReturnReason reasonCode,
      int qty,
      ReturnStatus status,
      Long refundAmountKrw,
      UUID replacementLineId,
      CarrierCode pickupCarrier,
      String pickupTrackingNo,
      Instant requestedAt,
      /** Seller id, used to open the claim chat thread. */
      long sellerId,
      /** Seller's rejection reason, set once status is REJECTED. */
      String rejectReason,
      Instant helpRequestedAt,
      /** Business-day escalation deadline once help is requested (BusinessDays, 10 days). */
      Instant helpEscalationDueAt,
      /** Exchange shipment carrier and tracking number, set when an EXCHANGE is completed. */
      CarrierCode exchangeCarrier,
      String exchangeTrackingNo,
      /**
       * When the seller confirmed the return arrived; starts the 3-business-day auto-refund clock.
       */
      Instant receivedAt) {}

  public record RejectRequest(@NotBlank @Size(max = 500) String reason) {}

  public record PickupRequest(
      @NotNull CarrierCode carrier,
      @NotBlank @Pattern(regexp = "^[A-Za-z0-9-]{4,40}$") String trackingNo) {}

  /**
   * Inspection result. A passed EXCHANGE must carry the exchange shipment's carrier and tracking
   * number (both or neither); the service enforces that.
   */
  public record InspectionRequest(
      boolean passed,
      @Size(max = 500) String note,
      CarrierCode exchangeCarrier,
      @Pattern(regexp = "^[A-Za-z0-9-]{4,40}$") String exchangeTrackingNo) {}
}
