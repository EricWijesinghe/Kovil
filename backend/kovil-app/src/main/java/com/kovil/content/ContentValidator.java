package com.kovil.content;

import com.kovil.ads.UrlPolicy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Structured-block rules for CMS pages. Only four block types exist; raw HTML is not accepted. */
public final class ContentValidator {

  static final int MAX_TITLE = 200;
  static final int MAX_SEO_TITLE = 70;
  static final int MAX_SEO_DESCRIPTION = 160;
  static final int MAX_BLOCKS_PER_LOCALE = 100;
  static final int MAX_TEXT = 5000;
  static final int MAX_LABEL = 200;
  static final int MAX_ALT = 300;

  private static final Pattern LOCALE = Pattern.compile("^[a-z]{2}(-[A-Za-z]{2,4})?$");
  private static final Pattern SLUG = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");
  private static final Set<String> KINDS = Set.of("BLOG", "NEWS", "LANDING");
  private static final Set<String> TEXT_BLOCKS = Set.of("heading", "paragraph");

  private final Set<String> assetHosts;

  public ContentValidator(Set<String> assetHosts) {
    this.assetHosts = Set.copyOf(assetHosts);
  }

  /** Every rule a page must pass before it is stored. Empty means valid. */
  public List<String> violations(
      String kind,
      String slug,
      Map<String, String> title,
      Map<String, List<Map<String, Object>>> body,
      Map<String, String> seoMeta) {
    List<String> out = new ArrayList<>();
    if (kind == null || !KINDS.contains(kind)) {
      out.add("kind must be BLOG, NEWS or LANDING");
    }
    if (slug == null || slug.length() > 96 || !SLUG.matcher(slug).matches()) {
      out.add("slug must be lowercase words joined by hyphens, max 96 characters");
    }
    checkTitles(title, out);
    checkBodies(body, out);
    checkSeo(seoMeta, out);
    return out;
  }

  private static void checkTitles(Map<String, String> title, List<String> out) {
    if (title == null || title.isEmpty()) {
      out.add("title needs at least one locale");
      return;
    }
    title.forEach(
        (locale, text) -> {
          checkLocale(locale, out);
          if (text == null || text.isBlank() || text.length() > MAX_TITLE) {
            out.add("title for " + locale + " must be 1-" + MAX_TITLE + " characters");
          }
        });
  }

  private void checkBodies(Map<String, List<Map<String, Object>>> body, List<String> out) {
    if (body == null || body.isEmpty()) {
      out.add("body needs at least one locale");
      return;
    }
    body.forEach(
        (locale, blocks) -> {
          checkLocale(locale, out);
          if (blocks == null || blocks.size() > MAX_BLOCKS_PER_LOCALE) {
            out.add(
                "body for " + locale + " must have at most " + MAX_BLOCKS_PER_LOCALE + " blocks");
          } else {
            blocks.forEach(b -> out.addAll(blockViolations(b)));
          }
        });
  }

  /** Returns the violations for one block. Unknown block types are rejected. */
  List<String> blockViolations(Map<String, Object> block) {
    List<String> out = new ArrayList<>();
    Object type = block == null ? null : block.get("type");
    if (type instanceof String t && TEXT_BLOCKS.contains(t)) {
      int max = "heading".equals(t) ? MAX_LABEL : MAX_TEXT;
      requireText(block.get("text"), max, out);
    } else if ("image".equals(type)) {
      requireText(block.get("alt"), MAX_ALT, out);
      if (!(block.get("src") instanceof String src) || !UrlPolicy.isAllowedAsset(src, assetHosts)) {
        out.add("image src must be a KOVIL host over https");
      }
    } else if ("link".equals(type)) {
      requireText(block.get("label"), MAX_LABEL, out);
      if (!(block.get("href") instanceof String href)
          || !UrlPolicy.isAllowedLink(href, assetHosts)) {
        out.add("link href must be https or a same-site path");
      }
    } else {
      out.add("unknown block type");
    }
    return out;
  }

  private static void checkSeo(Map<String, String> seo, List<String> out) {
    if (seo == null) {
      return;
    }
    if (seo.get("title") != null && seo.get("title").length() > MAX_SEO_TITLE) {
      out.add("seo title max " + MAX_SEO_TITLE + " characters");
    }
    if (seo.get("description") != null && seo.get("description").length() > MAX_SEO_DESCRIPTION) {
      out.add("seo description max " + MAX_SEO_DESCRIPTION + " characters");
    }
  }

  private static void checkLocale(String locale, List<String> out) {
    if (locale == null || !LOCALE.matcher(locale).matches()) {
      out.add("invalid locale: " + locale);
    }
  }

  private static void requireText(Object value, int max, List<String> out) {
    if (!(value instanceof String s) || s.isBlank() || s.length() > max) {
      out.add("text field must be 1-" + max + " characters");
    }
  }
}
