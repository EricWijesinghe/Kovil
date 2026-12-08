package com.kovil.translation.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hides personal data (email, phone, account-like digits) and protected values (amounts, numerals,
 * product codes) behind placeholder tokens before the provider call, then restores the originals. A
 * single pass with one alternation keeps placeholders from being matched again.
 */
final class PlaceholderMasker {

  private static final String TOKEN_FORMAT = "[[P%d]]";

  private static final Pattern PROTECTED =
      Pattern.compile(
          "(?<email>[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+)"
              + "|(?<phone>(?<!\\d)(?:\\+82[-.\\s]?)?0?1[016-9]"
              + "[-.\\s]?\\d{3,4}[-.\\s]?\\d{4}(?!\\d)"
              + "|(?<!\\d)0\\d{1,2}[-.\\s]?\\d{3,4}[-.\\s]?\\d{4}(?!\\d))"
              + "|(?<account>(?<![\\w-])\\d{2,6}(?:-\\d{2,8}){2,}(?![\\w-])"
              + "|(?<!\\d)\\d{10,16}(?!\\d))"
              + "|(?<code>(?<![A-Za-z0-9])[A-Z]{2,}[-_]?\\d[A-Za-z0-9-]*(?![A-Za-z0-9]))"
              + "|(?<amount>[₩$€£¥]?\\d[\\d,]*(?:\\.\\d+)?%?(?:\\s?(?:원|KRW|USD|EUR|JPY))?)");

  /** Masked text plus the original values, indexed by placeholder number. */
  record Masked(String text, List<String> originals) {

    /**
     * Puts the originals back. Empty when the provider dropped or duplicated a placeholder, so the
     * caller can fall back instead of returning text with a missing or wrong value.
     */
    Optional<String> restore(String translated) {
      String out = translated;
      for (int i = 0; i < originals.size(); i++) {
        String token = token(i);
        if (count(translated, token) != 1) {
          return Optional.empty();
        }
        out = out.replace(token, originals.get(i));
      }
      return Optional.of(out);
    }
  }

  private PlaceholderMasker() {}

  static Masked mask(String text) {
    Matcher matcher = PROTECTED.matcher(text);
    StringBuilder out = new StringBuilder();
    List<String> originals = new ArrayList<>();
    while (matcher.find()) {
      matcher.appendReplacement(out, Matcher.quoteReplacement(token(originals.size())));
      originals.add(matcher.group());
    }
    matcher.appendTail(out);
    return new Masked(out.toString(), List.copyOf(originals));
  }

  static String token(int index) {
    return String.format(TOKEN_FORMAT, index);
  }

  private static int count(String text, String token) {
    int found = 0;
    int from = text.indexOf(token);
    while (from >= 0) {
      found++;
      from = text.indexOf(token, from + token.length());
    }
    return found;
  }
}
