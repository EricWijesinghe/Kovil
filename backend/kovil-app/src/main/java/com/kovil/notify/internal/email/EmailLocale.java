package com.kovil.notify.internal.email;

import java.util.Locale;
import java.util.Map;

/**
 * Maps a request or profile locale onto one of the four email locales. Unknown falls back to en.
 */
final class EmailLocale {

  static final String KO = "ko";
  static final String EN = "en";
  static final String ZH_HANS = "zh-Hans";
  static final String VI = "vi";

  private static final Map<String, LocaleCopy> COPY =
      Map.of(
          KO, EmailCopyKo.copy(),
          EN, EmailCopyEn.copy(),
          ZH_HANS, EmailCopyZhHans.copy(),
          VI, EmailCopyVi.copy());

  private EmailLocale() {}

  static String language(String locale) {
    if (locale == null || locale.isBlank()) {
      return EN;
    }
    String tag = locale.trim().replace('_', '-').toLowerCase(Locale.ROOT);
    if (tag.startsWith("ko")) {
      return KO;
    }
    if (tag.startsWith("vi")) {
      return VI;
    }
    if (tag.startsWith("zh")) {
      boolean traditional = tag.contains("hant") || tag.endsWith("-tw") || tag.endsWith("-hk");
      return traditional ? EN : ZH_HANS;
    }
    return EN;
  }

  static LocaleCopy copyFor(String locale) {
    return COPY.get(language(locale));
  }
}
