package com.kovil.analytics.internal;

/**
 * Funnel steps. Clients may send only the browse and cart steps; checkout and purchase are
 * server-side.
 */
public enum EventType {
  PRODUCT_VIEW(true),
  ADD_TO_CART(true),
  CHECKOUT_START(false),
  PURCHASE(false);

  private final boolean clientSent;

  EventType(boolean clientSent) {
    this.clientSent = clientSent;
  }

  public boolean clientSent() {
    return clientSent;
  }
}
