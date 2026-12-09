package com.kovil.system.fx;

import java.util.List;

/**
 * Foreign currencies with a display rate. Mirrors DISPLAY_CURRENCIES (minus KRW) in apps/customer
 * prefs.
 */
public final class FxCurrencies {

  public static final List<String> SUPPORTED = List.of("USD", "JPY", "CNY", "VND", "MXN");

  private FxCurrencies() {}
}
