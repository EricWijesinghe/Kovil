package com.kovil.ads;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Structured block creatives: text lengths and URL policy. Images and CTA links are checked here.
 */
public final class BlockCreativeValidator {

  static final int MAX_HEADLINE = 60;
  static final int MAX_CTA = 20;

  private final Set<String> assetHosts;

  public BlockCreativeValidator(Set<String> assetHosts) {
    this.assetHosts = Set.copyOf(assetHosts);
  }

  /** Returns violations for a block creative. Empty means acceptable. */
  public List<String> violations(String headline, String cta, String imageUrl, String ctaUrl) {
    List<String> out = new ArrayList<>();
    if (headline == null || headline.isBlank() || headline.length() > MAX_HEADLINE) {
      out.add("headline must be 1-" + MAX_HEADLINE + " characters");
    }
    if (cta == null || cta.isBlank() || cta.length() > MAX_CTA) {
      out.add("cta must be 1-" + MAX_CTA + " characters");
    }
    if (imageUrl == null || !UrlPolicy.isAllowedAsset(imageUrl, assetHosts)) {
      out.add("image must be served from a KOVIL host over https");
    }
    if (ctaUrl == null || !UrlPolicy.isAllowedLink(ctaUrl, assetHosts)) {
      out.add("cta link must be https or a same-site path");
    }
    return out;
  }
}
