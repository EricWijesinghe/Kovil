package com.kovil.integration.kakaolocal;

import com.kovil.system.api.IntegrationCredentials;
import com.kovil.system.api.IntegrationProbe;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Test connection for the geocoding provider (Kakao Local REST key). The key is the only input; the
 * lookup is a read-only address search. No runtime consumer exists yet (see spec 2.18).
 */
@Component
class KakaoLocalProbe implements IntegrationProbe {

  static final String VENDOR = "maps";
  static final String SECRET_KEY = "integrations.maps.kakao_api_key";
  static final String SAMPLE_QUERY = "세종대로 110";
  private static final String SEARCH_PATH = "/v2/local/search/address.json";

  private final RestClient.Builder builder;
  private final String baseUrl;
  private final IntegrationCredentials credentials;

  KakaoLocalProbe(
      RestClient.Builder builder,
      @Value("${kovil.integration.kakao-local.base-url:https://dapi.kakao.com}") String baseUrl,
      IntegrationCredentials credentials) {
    this.builder = builder;
    this.baseUrl = baseUrl;
    this.credentials = credentials;
  }

  @Override
  public String vendor() {
    return VENDOR;
  }

  @Override
  public boolean configured() {
    return credentials.enabled(VENDOR) && credentials.secret(SECRET_KEY).isPresent();
  }

  @Override
  public ProbeResult probe() {
    String key = credentials.secret(SECRET_KEY).orElse(null);
    if (key == null || !credentials.enabled(VENDOR)) {
      return ProbeResult.notConfigured();
    }
    try {
      builder
          .baseUrl(baseUrl)
          .build()
          .get()
          .uri(uri -> uri.path(SEARCH_PATH).queryParam("query", SAMPLE_QUERY).build())
          .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + key)
          .retrieve()
          .toBodilessEntity();
      return ProbeResult.passed();
    } catch (RestClientResponseException e) {
      HttpStatusCode status = e.getStatusCode();
      return status.is4xxClientError() ? ProbeResult.rejected() : ProbeResult.unreachable();
    } catch (RestClientException e) {
      return ProbeResult.unreachable();
    }
  }
}
