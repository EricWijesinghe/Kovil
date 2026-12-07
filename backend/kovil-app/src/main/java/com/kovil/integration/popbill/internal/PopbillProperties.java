package com.kovil.integration.popbill.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Env: KOVIL_POPBILL_LINK_ID, KOVIL_POPBILL_SECRET_KEY (Base64, HMAC key), KOVIL_POPBILL_CORP_NUM
 * (member business number). Adapter is active only when kovil.taxinvoice.provider=popbill.
 */
@ConfigurationProperties("kovil.popbill")
public record PopbillProperties(
    String baseUrl, String authUrl, String linkId, String secretKey, String corpNum) {

  static final String DEFAULT_BASE_URL = "https://popbill.com";
  static final String DEFAULT_AUTH_URL = "https://auth.linkhub.co.kr";

  public PopbillProperties {
    baseUrl = baseUrl == null || baseUrl.isBlank() ? DEFAULT_BASE_URL : baseUrl;
    authUrl = authUrl == null || authUrl.isBlank() ? DEFAULT_AUTH_URL : authUrl;
    linkId = linkId == null ? "" : linkId;
    secretKey = secretKey == null ? "" : secretKey;
    corpNum = corpNum == null ? "" : corpNum;
  }

  boolean configured() {
    return !linkId.isBlank() && !secretKey.isBlank() && !corpNum.isBlank();
  }

  /** Keeps the HMAC key out of logs and actuator dumps. */
  @Override
  public String toString() {
    return "PopbillProperties[baseUrl="
        + baseUrl
        + ", authUrl="
        + authUrl
        + ", linkId="
        + linkId
        + ", secretKey=***, corpNum="
        + corpNum
        + "]";
  }
}
