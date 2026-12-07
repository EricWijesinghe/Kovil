package com.kovil.ads;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Allowlist validator for partner and staff HTML creatives (ADR-035). It rejects rather than
 * rewrites: a creative with any disallowed tag, attribute, URL or CSS construct never reaches
 * review as clean markup. Served inside a sandboxed iframe with CSP on a separate origin.
 */
public final class HtmlCreativeValidator {

  public static final int MAX_BYTES = 200 * 1024;

  private static final Set<String> TAGS =
      Set.of(
          "div",
          "span",
          "p",
          "a",
          "img",
          "h1",
          "h2",
          "h3",
          "h4",
          "h5",
          "h6",
          "ul",
          "ol",
          "li",
          "strong",
          "em",
          "b",
          "i",
          "u",
          "small",
          "br",
          "section",
          "article",
          "header",
          "footer",
          "figure",
          "figcaption",
          "style");
  private static final Set<String> VOID_TAGS = Set.of("br", "img");
  private static final Set<String> ATTRS =
      Set.of(
          "class", "id", "href", "src", "alt", "title", "width", "height", "style", "lang", "dir");

  private static final Pattern TAG_OPEN =
      Pattern.compile(
          "<([a-zA-Z][a-zA-Z0-9]*)((?:\\s+[a-zA-Z_:][-a-zA-Z0-9_:.]*"
              + "(?:\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s\"'=<>`]+))?)*)\\s*/?>");
  private static final Pattern TAG_CLOSE = Pattern.compile("</([a-zA-Z][a-zA-Z0-9]*)\\s*>");
  private static final Pattern ATTR =
      Pattern.compile(
          "\\s+([a-zA-Z_:][-a-zA-Z0-9_:.]*)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'=<>`]+)))?");
  private static final Pattern STYLE_BLOCK =
      Pattern.compile(
          "<style\\b[^>]*>(.*?)</style\\b[^>]*>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
  private static final Pattern STYLE_OPEN = Pattern.compile("<style\\b", Pattern.CASE_INSENSITIVE);
  private static final Pattern ARIA = Pattern.compile("aria-[a-z]+");

  private final Set<String> assetHosts;

  /**
   * @param assetHosts hosts KOVIL controls; images and CSS may load only from these
   */
  public HtmlCreativeValidator(Set<String> assetHosts) {
    this.assetHosts = Set.copyOf(assetHosts);
  }

  /** Returns every violation found. Empty means the markup may enter review. */
  public List<String> violations(String html) {
    if (html == null || html.isBlank()) {
      return List.of("html is empty");
    }
    if (html.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
      return List.of("html exceeds 200 KB");
    }
    if (html.indexOf('\0') >= 0) {
      return List.of("html contains a NUL byte");
    }
    List<String> out = new ArrayList<>();
    String body = checkStyleBlocks(html, out);
    scanTags(body, out);
    return out;
  }

  /** Checks each style block's CSS, then blanks it so its text is not scanned as markup. */
  private String checkStyleBlocks(String html, List<String> out) {
    Matcher blocks = STYLE_BLOCK.matcher(html);
    int closed = 0;
    while (blocks.find()) {
      closed++;
      out.addAll(CssPolicy.violations(blocks.group(1), assetHosts));
    }
    if (closed != count(STYLE_OPEN, html)) {
      out.add("style element is not closed");
    }
    return STYLE_BLOCK.matcher(html).replaceAll("<style></style>");
  }

  /** Every '<' must start an allowed tag. Bare '<' in text must be written as &lt;. */
  private void scanTags(String body, List<String> out) {
    for (int i = body.indexOf('<'); i >= 0; i = body.indexOf('<', i + 1)) {
      Matcher close = TAG_CLOSE.matcher(body).region(i, body.length());
      Matcher open = TAG_OPEN.matcher(body).region(i, body.length());
      if (close.lookingAt()) {
        checkClosing(close.group(1), out);
      } else if (open.lookingAt()) {
        checkOpening(open.group(1), open.group(2), out);
      } else {
        out.add("stray or disallowed markup at offset " + i);
      }
    }
  }

  private void checkClosing(String name, List<String> out) {
    String tag = name.toLowerCase(Locale.ROOT);
    if (!TAGS.contains(tag) || VOID_TAGS.contains(tag)) {
      out.add("closing tag not allowed: " + tag);
    }
  }

  private void checkOpening(String name, String attrText, List<String> out) {
    String tag = name.toLowerCase(Locale.ROOT);
    if (!TAGS.contains(tag)) {
      out.add("tag not allowed: " + tag);
      return;
    }
    Matcher attr = ATTR.matcher(attrText);
    while (attr.find()) {
      String value = firstNonNull(attr.group(2), attr.group(3), attr.group(4));
      checkAttribute(tag, attr.group(1).toLowerCase(Locale.ROOT), value, out);
    }
  }

  private void checkAttribute(String tag, String name, String value, List<String> out) {
    if (name.startsWith("on")) {
      out.add("event handler attribute not allowed: " + name);
    } else if (!ATTRS.contains(name) && !ARIA.matcher(name).matches()) {
      out.add("attribute not allowed: " + name);
    } else if (name.equals("href") && !UrlPolicy.isAllowedLink(value, assetHosts)) {
      out.add("unsafe href on " + tag);
    } else if (name.equals("src") && !UrlPolicy.isAllowedAsset(value, assetHosts)) {
      out.add("src outside KOVIL hosts on " + tag);
    } else if (name.equals("style")) {
      checkInlineStyle(value, out);
    }
  }

  private void checkInlineStyle(String value, List<String> out) {
    String css = UrlPolicy.normalize(value);
    if (css == null) {
      out.add("style attribute has ambiguous encoding");
    } else {
      out.addAll(CssPolicy.violations(css, assetHosts));
    }
  }

  private static String firstNonNull(String... values) {
    for (String v : values) {
      if (v != null) {
        return v;
      }
    }
    return "";
  }

  private static int count(Pattern pattern, String text) {
    Matcher m = pattern.matcher(text);
    int n = 0;
    while (m.find()) {
      n++;
    }
    return n;
  }
}
