package com.kovil.user.api;

import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Default masking for every user list, search and support response. Reveal stays on the audited PII
 * path.
 */
public final class UserMasking {

  private static final int PHONE_VISIBLE_DIGITS = 4;
  private static final int MIN_PHONE_DIGITS = 7;
  private static final Pattern WHITESPACE = Pattern.compile("[\\s\\p{Z}]+");
  private static final Pattern EMAIL_IN_TEXT =
      Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

  /** Runs of seven or more phone-like characters that are not part of a longer number. */
  private static final Pattern PHONE_IN_TEXT =
      Pattern.compile("(?<![0-9])\\+?[0-9][0-9 .()\\-]{5,}[0-9](?![0-9])");

  private UserMasking() {}

  /**
   * "alice@example.com" becomes "a***@e***.com": first letter of each part, the last domain label
   * kept.
   */
  public static String maskEmail(String email) {
    if (email == null) {
      return null;
    }
    int at = email.indexOf('@');
    if (at <= 0) {
      return "***";
    }
    String domain = email.substring(at + 1);
    int dot = domain.lastIndexOf('.');
    String host = dot < 0 ? domain : domain.substring(0, dot);
    String tld = dot < 0 ? "" : domain.substring(dot);
    String hostPart = host.isEmpty() ? "***" : firstChar(host) + "***";
    return firstChar(email) + "***@" + hostPart + tld;
  }

  /** Keeps the last four digits and the plus sign; every other digit becomes an asterisk. */
  public static String maskPhone(String phone) {
    if (phone == null) {
      return null;
    }
    String digits = phone.replaceAll("[^0-9]", "");
    if (digits.length() <= PHONE_VISIBLE_DIGITS) {
      return "*".repeat(digits.length());
    }
    return (phone.startsWith("+") ? "+" : "") + maskDigits(digits);
  }

  /** Each word keeps its first letter: "Ho-seok Lee" becomes "H****** L**". */
  public static String maskName(String name) {
    if (name == null) {
      return null;
    }
    return Arrays.stream(WHITESPACE.split(name.trim()))
        .filter(w -> !w.isEmpty())
        .map(w -> firstChar(w) + "*".repeat(w.codePointCount(0, w.length()) - 1))
        .collect(Collectors.joining(" "));
  }

  /**
   * Free text that can carry contact details (ticket summaries, sanction reasons): emails become
   * masked emails, and phone-like digit runs keep only their last four digits.
   */
  public static String scrubFreeText(String text) {
    if (text == null) {
      return null;
    }
    String withoutEmails = replaceAll(EMAIL_IN_TEXT, text, match -> maskEmail(match.group()));
    return replaceAll(PHONE_IN_TEXT, withoutEmails, UserMasking::maskPhoneLike);
  }

  /** A phone-like run with at least seven digits is masked; anything shorter is left as written. */
  private static String maskPhoneLike(Matcher match) {
    String run = match.group();
    String digits = run.replaceAll("[^0-9]", "");
    if (digits.length() < MIN_PHONE_DIGITS) {
      return run;
    }
    return (run.startsWith("+") ? "+" : "") + maskDigits(digits);
  }

  private static String maskDigits(String digits) {
    if (digits.length() <= PHONE_VISIBLE_DIGITS) {
      return "*".repeat(digits.length());
    }
    return "*".repeat(digits.length() - PHONE_VISIBLE_DIGITS)
        + digits.substring(digits.length() - PHONE_VISIBLE_DIGITS);
  }

  private static String firstChar(String text) {
    return text.substring(0, Character.charCount(text.codePointAt(0)));
  }

  private static String replaceAll(
      Pattern pattern, String text, java.util.function.Function<Matcher, String> replacement) {
    Matcher matcher = pattern.matcher(text);
    StringBuilder out = new StringBuilder();
    while (matcher.find()) {
      matcher.appendReplacement(out, Matcher.quoteReplacement(replacement.apply(matcher)));
    }
    matcher.appendTail(out);
    return out.toString();
  }
}
