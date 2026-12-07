package com.kovil.sellerassist.api;

import java.util.List;

/** Request and response shapes for the listing assistant. */
public final class SellerAssistDtos {

  private SellerAssistDtos() {}

  /** Seller-entered attributes plus alt text of up to 10 photos. Free text only; no PII. */
  public record ListingDraftRequest(
      String productName,
      String brand,
      String material,
      String color,
      String size,
      String condition,
      List<String> photoAltTexts) {}

  public record LocalizedText(String locale, String title, String description) {}

  /** code: COUNTERFEIT_TERM or PROHIBITED_ITEM; term: the matched keyword. */
  public record PolicyFlag(String code, String term) {}

  /** submittable is false while any policy flag is open; the seller edits the input and retries. */
  public record ListingDraft(
      List<LocalizedText> texts,
      String categoryCode,
      String sizeChartTemplate,
      List<PolicyFlag> policyFlags,
      boolean submittable) {}
}
