package com.kovil.notice.internal;

import java.util.Locale;

/** Picks the notice text for a reader: Korean for ko, English when stored, else Korean. */
final class NoticeLanguage {

  static final String KOREAN = "ko";

  private NoticeLanguage() {}

  static boolean isKorean(String locale) {
    if (locale == null || locale.isBlank()) {
      return false;
    }
    return locale.split("[-_]")[0].toLowerCase(Locale.ROOT).equals(KOREAN);
  }

  static String pick(String locale, String korean, String english) {
    if (isKorean(locale) || english == null) {
      return korean;
    }
    return english;
  }
}
