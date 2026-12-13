package com.kovil.returns.api;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.payment.api.RefundAccountBody;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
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
      /** C-33 claim evidence: RETURN media uploads owned by the buyer, READY before use. */
      @Size(max = 5) List<@NotNull UUID> photoMediaIds,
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
      /** Seller's return address snapshot, set once the claim is approved. Korean original. */
      String returnAddress,
      /** Return shipping fee the buyer pays (KRW), set once the claim is approved. */
      Long returnFeeKrw,
      /** Buyer free-text note that came with the claim (max 500 chars). */
      String reasonNote,
      /** Photos attached to the claim. Set on the detail view only, null in lists. */
      Integer photoCount,
      /** Buyer display name, masked ("홍**"). Set on the detail view only, null in lists. */
      String buyerNameMasked,
      /** Replacement waybill carrier (S-29), set once the seller ships an EXCHANGE. */
      CarrierCode exchangeCarrier,
      String exchangeTrackingNo,
      Instant exchangeShippedAt) {}

  /**
   * A-16 discretionary (직권) refund on a help-requested claim; finance approves before money moves.
   */
  public record DiscretionaryRefundView(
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
      String decisionNote) {}

  public record DiscretionaryRefundRequest(
      @Positive long amountKrw, @NotBlank @Size(max = 500) String reason) {}

  public record DiscretionaryDecision(@Size(max = 500) String note) {
    /** Trimmed note, or null when none was sent. */
    public String cleanNote() {
      return note == null ? null : note.trim();
    }
  }

  /** Seller copy block for the buyer's pickup, plus the return shipping the refund deducts. */
  public record PickupInfoView(String copyText, long returnShippingDeductionKrw) {}

  public record RejectRequest(@NotBlank @Size(max = 500) String reason) {}

  public record PickupRequest(
      @NotNull CarrierCode carrier,
      @NotBlank @Pattern(regexp = "^[A-Za-z0-9-]{4,40}$") String trackingNo) {}

  public record InspectionRequest(boolean passed, @Size(max = 500) String note) {}

  /** S-29 replacement waybill for a passed EXCHANGE; same rules as the pickup waybill. */
  public record ExchangeShipmentRequest(
      @NotNull CarrierCode carrierCode,
      @NotBlank @Pattern(regexp = "^[A-Za-z0-9-]{4,40}$") String trackingNo) {}
}
