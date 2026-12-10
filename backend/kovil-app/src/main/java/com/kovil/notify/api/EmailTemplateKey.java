package com.kovil.notify.api;

import com.kovil.shared.error.ProblemException;
import java.util.Locale;
import java.util.Optional;

/**
 * Transactional and marketing email templates. {@link #version()} bumps when copy or layout changes
 * so the sent-mail record can say which text a customer received.
 */
public enum EmailTemplateKey {
  SIGNUP_OTP(1),
  ORDER_PLACED(1),
  ORDER_RECEIPT(1),
  PAYMENT_CONFIRMED(1),
  VIRTUAL_ACCOUNT_ISSUED(1),
  ORDER_SHIPPED(1),
  ORDER_DELIVERED(1),
  RETURN_UPDATE(1),
  PAYOUT_SENT(1),
  ACCOUNT_DELETION(1),
  MARKETING_NOTICE(1);

  private final int version;

  EmailTemplateKey(int version) {
    this.version = version;
  }

  public int version() {
    return version;
  }

  /** Maps the in-app template keys that already have email copy. Others stay plain text. */
  public static Optional<EmailTemplateKey> from(TemplateKey key) {
    return switch (key) {
      case ORDER_PLACED -> Optional.of(ORDER_PLACED);
      case ORDER_RECEIPT -> Optional.of(ORDER_RECEIPT);
      case PAYMENT_CONFIRMED -> Optional.of(PAYMENT_CONFIRMED);
      case ORDER_SHIPPED -> Optional.of(ORDER_SHIPPED);
      case ORDER_DELIVERED -> Optional.of(ORDER_DELIVERED);
      case MARKETING_NOTICE -> Optional.of(MARKETING_NOTICE);
      case PRICE_PROTECTION_AVAILABLE,
          WISHLIST_PRICE_DROP,
          QNA_ANSWERED,
          REFUND_CERTIFICATE,
          PRODUCT_TAKEN_DOWN,
          COMMISSION_CHANGED,
          PAYMENT_FEE_CHANGED,
          VIRTUAL_ACCOUNT_REMINDER,
          REFUND_COMPLETED,
          SHIPPING_DELAYED,
          EXCHANGE_SHIPPED,
          CHAT_ESCALATED,
          RESTOCK_ALERT,
          SELLER_NEW_ORDER,
          SELLER_ADMIN_JOINED,
          SELLER_WARNING,
          SELLER_COMMISSION_NOTICE,
          SELLER_REPLY_OVERDUE,
          FEE_RATE_NOTICE,
          PURCHASE_AUTO_CONFIRMED ->
          Optional.empty();
    };
  }

  /** Parses a URL path segment; unknown names are a 404, not a 500. */
  public static EmailTemplateKey parse(String key) {
    try {
      return valueOf(key.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw ProblemException.notFound("unknown email template");
    }
  }
}
