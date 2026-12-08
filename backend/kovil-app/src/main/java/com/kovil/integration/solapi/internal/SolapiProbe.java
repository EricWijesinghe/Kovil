package com.kovil.integration.solapi.internal;

import com.kovil.system.api.IntegrationProbe;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Test connection for SOLAPI: reads the cash balance, a read-only call that needs valid keys. */
@Component
class SolapiProbe implements IntegrationProbe {

  static final String BALANCE_PATH = "/cash/v1/balance";

  private final RestClient.Builder builder;
  private final String baseUrl;
  private final SolapiSettings settings;
  private final Clock clock;

  SolapiProbe(
      RestClient.Builder builder,
      @Value("${kovil.integration.solapi.base-url:https://api.solapi.com}") String baseUrl,
      SolapiSettings settings,
      Clock clock) {
    this.builder = builder;
    this.baseUrl = baseUrl;
    this.settings = settings;
    this.clock = clock;
  }

  @Override
  public String vendor() {
    return SolapiSettings.VENDOR;
  }

  @Override
  public boolean configured() {
    return settings.configured();
  }

  @Override
  public ProbeResult probe() {
    SolapiSettings.Keys keys = settings.keys().orElse(null);
    if (keys == null) {
      return ProbeResult.notConfigured();
    }
    String date = clock.instant().truncatedTo(ChronoUnit.SECONDS).toString();
    try {
      builder
          .baseUrl(baseUrl)
          .build()
          .get()
          .uri(BALANCE_PATH)
          .header(
              HttpHeaders.AUTHORIZATION,
              SolapiAuth.header(keys.apiKey(), keys.apiSecret(), date, SolapiAuth.newSalt()))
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
