package com.kovil.user.api;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Masking for support screens. A masked value never carries the full personal value. */
public final class PiiMask {

  private static final int PHONE_VISIBLE_DIGITS = 4;

  private PiiMask() {}

  /** "Minho Kim" becomes "M** K**". */
  public static String name(String name) {
    if (name == null || name.isBlank()) {
      return null;
    }
    return Arrays.stream(name.trim().split("\s+"))
        .map(token -> token.substring(0, 1) + "**")
        .collect(Collectors.joining(" "));
  }

  /** "minho@kovil.app" becomes "m***@kovil.app". */
  public static String email(String email) {
    if (email == null) {
      return null;
    }
    int at = email.indexOf('@');
    if (at < 1) {
      return "***";
    }
    return email.charAt(0) + "***" + email.substring(at);
  }

  /** Keeps the last four digits: "+821012345678" becomes "+********5678". */
  public static String phone(String phone) {
    if (phone == null) {
      return null;
    }
    int digits = (int) phone.chars().filter(Character::isDigit).count();
    StringBuilder out = new StringBuilder(phone.length());
    int seen = 0;
    for (char c : phone.toCharArray()) {
      if (Character.isDigit(c)) {
        seen++;
        out.append(seen > digits - PHONE_VISIBLE_DIGITS ? c : '*');
      } else {
        out.append(c);
      }
    }
    return out.toString();
  }
}
