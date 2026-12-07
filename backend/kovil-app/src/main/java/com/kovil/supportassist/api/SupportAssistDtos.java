package com.kovil.supportassist.api;

import java.util.List;
import java.util.UUID;

/** Request and response bodies for the support assistant. */
public final class SupportAssistDtos {

  private SupportAssistDtos() {}

  public record ConsentStatus(boolean consented, String version) {}

  public record ConsentRequest(String version) {}

  public record AskRequest(String message, String locale) {}

  /** intent is FAQ, ORDER_STATUS or HANDOFF. ticketId is set only on HANDOFF. */
  public record Answer(
      String intent,
      String answer,
      List<FaqSource> sources,
      List<OrderStatusLine> orders,
      UUID ticketId) {}

  public record FaqSource(String slug, String title) {}

  /** Status only: no address, items or payment data leave the server. */
  public record OrderStatusLine(String orderNo, String status, long totalKrw) {}
}
