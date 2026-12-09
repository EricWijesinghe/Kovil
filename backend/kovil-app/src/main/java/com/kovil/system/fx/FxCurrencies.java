package com.kovil.system.fx;

import java.util.List;

/** Currencies a customer can pick for the second price line. Mirrors apps/customer fxMath. */
public final class FxCurrencies {

  public static final List<String> SUPPORTED =
      List.of("USD", "JPY", "CNY", "EUR", "GBP", "THB", "VND");

  private FxCurrencies() {}
}
