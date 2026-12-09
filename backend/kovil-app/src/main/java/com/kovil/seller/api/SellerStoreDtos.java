package com.kovil.seller.api;

import java.time.Instant;

/** Store settings and delisting shapes (S-05, #245, #343). Money is whole KRW. */
public final class SellerStoreDtos {

  private SellerStoreDtos() {}

  /**
   * Full replacement of editable settings. Null fee means 0; null free-shipping threshold = none.
   */
  public record StoreSettingsDraft(
      String introKo,
      Long shippingFeeKrw,
      Long freeShippingMinKrw,
      String returnAddress,
      Long returnFeeKrw,
      String alimtalkPhone) {}

  /**
   * introEn is empty when the translation provider is dormant; the UI then shows the Korean text.
   */
  public record StoreSettingsView(
      String introKo,
      String introEn,
      long shippingFeeKrw,
      Long freeShippingMinKrw,
      String returnAddress,
      long returnFeeKrw,
      String alimtalkPhone,
      Instant updatedAt) {}

  /** Staff call-out contact of a seller (alimtalk phone). Used during chat escalation. */
  public record SellerContactView(long userId, String phone) {}

  public record DelistingDraft(String reason) {}

  public record DelistingRequestView(long id, String status, Instant requestedAt) {}
}
