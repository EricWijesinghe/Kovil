package com.kovil.translation.api;

import java.util.List;
import java.util.Set;

/**
 * The 21 app locales (owner rule). Korean is the source; every other code is a translation target.
 */
public final class SupportedLocales {

  public static final String SOURCE = "ko";

  public static final Set<String> CODES =
      Set.of(
          "en", "ko", "ja", "zh-Hans", "vi", "th", "ru", "ar", "ur", "hi", "bn", "ne", "si", "my",
          "km", "mn", "kk", "ky", "uz", "id", "tl");

  /** Every locale a product or chat message may be translated into (all except the source). */
  public static final List<String> TARGETS =
      CODES.stream().filter(c -> !SOURCE.equals(c)).sorted().toList();

  private SupportedLocales() {}
}
