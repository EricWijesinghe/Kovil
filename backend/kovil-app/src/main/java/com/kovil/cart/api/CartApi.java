package com.kovil.cart.api;

import java.util.List;

/** Port used by checkout. Implemented inside the cart module. */
public interface CartApi {

  /** Lines to buy; empty when the cart holds nothing. */
  List<CartLine> checkoutLines(long userId);

  /** Empties the cart once an order was created from it. */
  void clear(long userId);
}
