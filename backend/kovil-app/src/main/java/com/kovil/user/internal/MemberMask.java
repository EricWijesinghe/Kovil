package com.kovil.user.internal;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Display masks for admin member search (A-22). Unmasked values appear only after a reveal. */
public final class MemberMask {

  static final String BULLETS = "••••";
  static final int EMAIL_KEPT = 2;
  static final int PHONE_KEPT_DIGITS = 4;

  private MemberMask() {}

  /** "Mia Tran" becomes "M** T***": first letter of each word, the rest starred. */
  public static String name(String name) {
    if (name == null || name.isBlank()) {
      return null;
    }
    return Arrays.stream(name.strip().split("\s+"))
        .map(MemberMask::maskWord)
        .collect(Collectors.joining(" "));
  }

  private static String maskWord(String word) {
    return word.charAt(0) + "*".repeat(word.length() - 1);
  }

  /** "mia@gmail.com" becomes "mi••••@gmail.com". */
  public static String email(String email) {
    if (email == null) {
      return null;
    }
    int at = email.indexOf('@');
    if (at <= 0) {
      return BULLETS;
    }
    return email.substring(0, Math.min(EMAIL_KEPT, at)) + BULLETS + email.substring(at);
  }

  /** Every digit except the last four becomes a bullet; separators stay. */
  public static String phone(String phone) {
    if (phone == null) {
      return null;
    }
    int digitsSeen = 0;
    int total = (int) phone.chars().filter(Character::isDigit).count();
    StringBuilder out = new StringBuilder(phone.length());
    for (char c : phone.toCharArray()) {
      if (!Character.isDigit(c)) {
        out.append(c);
        continue;
      }
      digitsSeen++;
      out.append(total - digitsSeen < PHONE_KEPT_DIGITS ? c : '•');
    }
    return out.toString();
  }
}
