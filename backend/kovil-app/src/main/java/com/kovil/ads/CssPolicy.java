package com.kovil.ads;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** CSS checks for creative {@code <style>} blocks and {@code style} attributes. */
final class CssPolicy {

  private static final Pattern FORBIDDEN =
      Pattern.compile(
          "expression\\s*\\(|behavio(?:u)?r\\s*:|-moz-binding|@import|@charset|@namespace|"
              + "javascript:|vbscript:|data:|image-set\\s*\\(|image\\s*\\(|src\\s*\\(|\\\\|<");
  private static final Pattern URL_FUNCTION =
      Pattern.compile(
          "url\\(\\s*(['\"]?)(.*?)\\1\\s*\\)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

  private CssPolicy() {}

  /** Returns violations; empty when the CSS is acceptable. */
  static List<String> violations(String css, Set<String> assetHosts) {
    List<String> out = new ArrayList<>();
    String lower = css.toLowerCase(Locale.ROOT);
    if (FORBIDDEN.matcher(lower).find()) {
      out.add("css contains a forbidden construct");
    }
    Matcher m = URL_FUNCTION.matcher(css);
    int matched = 0;
    while (m.find()) {
      matched++;
      if (!UrlPolicy.isAllowedAsset(m.group(2).trim(), assetHosts)) {
        out.add("css url() points outside allowed hosts");
      }
    }
    if (matched != countOf(lower, "url(")) {
      out.add("css url() is malformed");
    }
    return out;
  }

  private static int countOf(String haystack, String needle) {
    int count = 0;
    for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) {
      count++;
    }
    return count;
  }
}
