package com.kovil.settlement.internal;

import java.util.Optional;
import java.util.Set;

/**
 * Maps a stored payment to its payment_method_fee_policy method (plan 2.9: overseas card, domestic
 * card, bank transfer). Empty means no priced method, so the default policy rate applies.
 */
final class PgFeeMethod {

  static final String OVERSEAS_CARD = "OVERSEAS_CARD";
  static final String DOMESTIC_CARD = "DOMESTIC_CARD";
  static final String BANK_TRANSFER = "BANK_TRANSFER";

  /**
   * payment.card_brand labels the Toss mapper stores for the overseas network issuer codes (4V, 4M,
   * 4J, 3C, 7A, 6D). A Korean-issued card carries its Korean issuer's label instead.
   */
  static final Set<String> OVERSEAS_CARD_BRANDS =
      Set.of("VISA", "Mastercard", "JCB", "UnionPay", "American Express", "다이너스 클럽");

  private PgFeeMethod() {}

  /**
   * method is payment.method (CARD, EASY_PAY, VBANK, ...); domesticCard is payment.is_domestic_card
   * where known. Easy pay has no rate row of its own yet, so it falls back to the default.
   */
  static Optional<String> classify(String method, String cardBrand, Boolean domesticCard) {
    if ("CARD".equals(method)) {
      // A stored domestic flag is authoritative; the issuer label is the fallback.
      boolean overseas =
          domesticCard != null
              ? !domesticCard
              : cardBrand != null && OVERSEAS_CARD_BRANDS.contains(cardBrand);
      return Optional.of(overseas ? OVERSEAS_CARD : DOMESTIC_CARD);
    }
    if ("VBANK".equals(method) || "TRANSFER".equals(method)) {
      return Optional.of(BANK_TRANSFER);
    }
    return Optional.empty();
  }
}
