package com.kovil.ai.api;

import java.util.List;
import java.util.regex.Pattern;

/**
 * The one redactor for text that leaves the service (ADR-037, PIPA). Masks KR phone numbers, email,
 * resident registration numbers (RRN, incl. foreign 외국인등록번호), card numbers, bank accounts and
 * street addresses. Rules run in order: a more specific match masks first, so the label is precise.
 * shortcut: addresses and bank accounts are pattern-based, not a gazetteer; extend with real
 * samples.
 */
public final class PiiRedactor {

  private record Rule(Pattern pattern, String mask) {
    String apply(String text) {
      return pattern.matcher(text).replaceAll(mask);
    }
  }

  private static final List<Rule> RULES =
      List.of(
          new Rule(
              Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+"), "[EMAIL]"),
          new Rule(Pattern.compile("(?<!\\d)\\d{6}[-\\s]?[1-8]\\d{6}(?!\\d)"), "[RRN]"),
          new Rule(Pattern.compile("(?<!\\d)(?:\\d[ -]?){12,18}\\d(?!\\d)"), "[CARD]"),
          new Rule(
              Pattern.compile(
                  "(?<!\\d)(?:\\+82[-.\\s]?0?1[016-9]|01[016-9])[-.\\s]?\\d{3,4}[-.\\s]?\\d{4}(?!\\d)"),
              "[PHONE]"),
          new Rule(
              Pattern.compile("(?<!\\d)0(?:2|[3-6][1-5]?)[-.\\s]?\\d{3,4}[-.\\s]?\\d{4}(?!\\d)"),
              "[PHONE]"),
          new Rule(
              Pattern.compile(
                  "(?i)(?:계좌(?:번호)?|account(?:\\s*(?:no|number))?|acct\\.?)\\s*[:：#.]?\\s*\\d[\\d-]{7,}\\d"),
              "[BANK_ACCOUNT]"),
          new Rule(Pattern.compile("(?<!\\d)\\d{3,6}-\\d{2,6}-\\d{4,8}(?!\\d)"), "[BANK_ACCOUNT]"),
          new Rule(
              Pattern.compile(
                  "[가-힣]+(?:특별시|광역시|특별자치시|특별자치도|도|시)\\s+(?:[가-힣]+(?:시|군|구)\\s+)*[가-힣0-9]+(?:대로|로|길)\\s?\\d+(?:-\\d+)?"),
              "[ADDRESS]"),
          new Rule(Pattern.compile("\\d{1,4}동\\s?\\d{1,5}호"), "[ADDRESS]"),
          new Rule(Pattern.compile("[가-힣]+\\s?\\d+(?:-\\d+)?번지"), "[ADDRESS]"),
          new Rule(Pattern.compile("[가-힣0-9]+(?:대로|로|길)\\s?\\d+(?:-\\d+)?"), "[ADDRESS]"));

  private PiiRedactor() {}

  /** Returns the text with personal data masked; empty string for null. */
  public static String redact(String text) {
    if (text == null) {
      return "";
    }
    String out = text;
    for (Rule rule : RULES) {
      out = rule.apply(out);
    }
    return out;
  }
}
