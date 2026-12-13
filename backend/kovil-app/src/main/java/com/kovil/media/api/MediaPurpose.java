package com.kovil.media.api;

/**
 * Why a file was uploaded. The prefix namespaces the object key; {@code publicVariants} decides
 * whether variants are served from the CDN path (true) or only through a short-lived signed GET.
 */
public enum MediaPurpose {
  PRODUCT("product/", true),
  REVIEW("review/", true),
  COMMUNITY("community/", true),
  RETURN("return/", false),
  SELLER_DOC("seller-doc/", false),
  SUPPORT("support/", false),
  CHAT("chat/", false),
  /** Developer-console logo override (ADMIN/DEVELOPER upload only); served in app-config. */
  BRAND("brand/", true);

  private final String prefix;
  private final boolean publicVariants;

  MediaPurpose(String prefix, boolean publicVariants) {
    this.prefix = prefix;
    this.publicVariants = publicVariants;
  }

  public String prefix() {
    return prefix;
  }

  public boolean publicVariants() {
    return publicVariants;
  }
}
