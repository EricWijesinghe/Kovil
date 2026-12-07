package com.kovil.telecom.api;

import java.util.UUID;

/** Published when a partner activates a line. Settlement consumes it to book the receivable. */
public final class TelecomEvents {

  private TelecomEvents() {}

  public record PartnerCommissionAccrued(UUID orderId, String partnerCode, long amountKrw) {}
}
