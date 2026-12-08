package com.kovil.notify.api;

/**
 * Message templates. Text per locale lives in the notify internals; variables are named
 * placeholders.
 */
public enum TemplateKey {
  ORDER_PLACED,
  ORDER_RECEIPT,
  SELLER_NEW_ORDER,
  PAYMENT_CONFIRMED,
  ORDER_SHIPPED,
  ORDER_DELIVERED,
  PRICE_PROTECTION_AVAILABLE,
  WISHLIST_PRICE_DROP,
  QNA_ANSWERED,
  VIRTUAL_ACCOUNT_REMINDER,
  MARKETING_NOTICE,
  REFUND_CERTIFICATE,
  PRODUCT_TAKEN_DOWN,
  REFUND_COMPLETED,
  SHIPPING_DELAYED,
  EXCHANGE_SHIPPED
}
