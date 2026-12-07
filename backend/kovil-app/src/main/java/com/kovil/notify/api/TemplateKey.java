package com.kovil.notify.api;

/**
 * Message templates. Text per locale lives in the notify internals; variables are named
 * placeholders.
 */
public enum TemplateKey {
  ORDER_PLACED,
  PAYMENT_CONFIRMED,
  ORDER_SHIPPED,
  ORDER_DELIVERED,
  PRICE_PROTECTION_AVAILABLE,
  MARKETING_NOTICE
}
