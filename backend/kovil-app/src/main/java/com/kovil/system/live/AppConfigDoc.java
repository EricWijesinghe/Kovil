package com.kovil.system.live;

import java.util.Map;

/**
 * Body of GET /v1/public/app-config: everything a client may customise at runtime without a
 * rebuild. Blank values are null; clients then keep their bundled defaults. {@code logo.url} is
 * null unless a custom logo is set, in which case clients show it instead of the locked asset.
 */
public record AppConfigDoc(
    long version,
    String appName,
    Logo logo,
    Colors colors,
    Map<String, String> social,
    Stores stores,
    Support support,
    Legal legal,
    Map<String, Boolean> features,
    String turnstileSiteKey,
    Versions versions) {

  public record Logo(String url, boolean custom) {}

  public record Colors(String primary, String action) {}

  public record Stores(String ios, String android) {}

  public record Support(String email, String phone, String hours, String kakaoUrl) {}

  public record Legal(
      String termsUrl,
      String privacyUrl,
      String sellerTermsUrl,
      String companyName,
      String ceoName,
      String businessRegNo,
      String mailOrderNo,
      String address) {}

  public record Versions(
      Map<String, String> min, Map<String, String> latest, String forceUpdateMode) {}
}
