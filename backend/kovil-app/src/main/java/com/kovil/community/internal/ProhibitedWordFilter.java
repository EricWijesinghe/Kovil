package com.kovil.community.internal;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Blocks community text that contains slurs or scam wording. Case-insensitive, whole words. */
final class ProhibitedWordFilter {

  private static final Pattern PATTERN =
      Pattern.compile(
          "\\b(scam|slur|kys|fraud link|wire me)\\b|씨발|병신|사기꾼", Pattern.CASE_INSENSITIVE);

  private ProhibitedWordFilter() {}

  /** The first prohibited term found in {@code text}, lower-cased, or empty when clean. */
  static Optional<String> find(String text) {
    Matcher matcher = PATTERN.matcher(text == null ? "" : text);
    return matcher.find()
        ? Optional.of(matcher.group().toLowerCase(Locale.ROOT))
        : Optional.empty();
  }
}
