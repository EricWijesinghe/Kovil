package com.kovil.content;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * URL rules for creative markup. Values are decoded first (entities, NFKC, control characters
 * removed) so obfuscated schemes such as {@code &#106;avascript:} are judged the way a browser will
 * see them. Anything still ambiguous after decoding is rejected.
 */
public final class UrlPolicy {

  private static final Pattern NUMERIC_ENTITY =
      Pattern.compile("&#([xX][0-9a-fA-F]{1,8}|[0-9]{1,10});?");
  private static final Pattern CONTROL_OR_SPACE = Pattern.compile("[\\x00-\\x20\\x7F]");
  private static final Pattern HTTPS_URL =
      Pattern.compile(
          "^https://([a-z0-9](?:[a-z0-9-]*[a-z0-9])?(?:\\.[a-z0-9-]+)*)(?::\\d{1,5})?(?:[/?#][^\\\\]*)?$");

  private UrlPolicy() {}

  /** Links may point to any https host, or to a path on the same site. */
  public static boolean isAllowedLink(String raw, Set<String> allowedHosts) {
    return isAllowed(raw, allowedHosts, false);
  }

  /** Assets (img src, CSS url()) may only load from KOVIL-controlled hosts or the same site. */
  public static boolean isAllowedAsset(String raw, Set<String> allowedHosts) {
    return isAllowed(raw, allowedHosts, true);
  }

  private static boolean isAllowed(String raw, Set<String> hosts, boolean assetOnly) {
    String url = normalize(raw);
    if (url == null || url.indexOf('\\') >= 0) {
      return false;
    }
    if (url.startsWith("/")) {
      return !url.startsWith("//");
    }
    int colon = url.indexOf(':');
    if (colon < 0 || colon > firstDelimiter(url)) {
      return false;
    }
    Matcher m = HTTPS_URL.matcher(url);
    return m.matches() && (!assetOnly || hosts.contains(m.group(1)));
  }

  /** Decodes entities, applies NFKC, strips controls and lowercases. Null if still ambiguous. */
  static String normalize(String raw) {
    if (raw == null) {
      return null;
    }
    String decoded = decodeNumeric(raw);
    if (decoded == null) {
      return null;
    }
    String nfkc = Normalizer.normalize(decoded.replace("&amp;", "&"), Normalizer.Form.NFKC);
    String compact = CONTROL_OR_SPACE.matcher(nfkc).replaceAll("").toLowerCase(Locale.ROOT);
    return compact.indexOf('&') >= 0 ? null : compact;
  }

  private static int firstDelimiter(String url) {
    int end = url.length();
    for (char c : new char[] {'/', '?', '#'}) {
      int idx = url.indexOf(c);
      if (idx >= 0 && idx < end) {
        end = idx;
      }
    }
    return end;
  }

  private static String decodeNumeric(String raw) {
    Matcher m = NUMERIC_ENTITY.matcher(raw);
    StringBuilder out = new StringBuilder();
    while (m.find()) {
      String digits = m.group(1);
      long cp =
          digits.charAt(0) == 'x' || digits.charAt(0) == 'X'
              ? Long.parseLong(digits.substring(1), 16)
              : Long.parseLong(digits);
      if (cp < 0 || cp > Character.MAX_CODE_POINT) {
        return null;
      }
      m.appendReplacement(out, Matcher.quoteReplacement(new String(Character.toChars((int) cp))));
    }
    m.appendTail(out);
    return out.toString();
  }
}
