package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

class CorsAllowlistTest {

  private static final List<String> ORIGINS =
      List.of("https://kovilstyle.com", "https://console.kovilstyle.com");

  @Test
  void allowsOnlyListedOrigins() {
    CorsConfiguration config = corsFor(ORIGINS);

    assertThat(config.checkOrigin("https://console.kovilstyle.com")).isNotNull();
    assertThat(config.checkOrigin("https://evil.example")).isNull();
    assertThat(config.checkOrigin("http://kovilstyle.com")).isNull();
    assertThat(config.checkOrigin("https://kovilstyle.com.evil.example")).isNull();
  }

  @Test
  void neverWildcardsOriginsAndAllowsCredentialsOnlyForListedOrigins() {
    CorsConfiguration config = corsFor(ORIGINS);

    assertThat(config.getAllowedOrigins()).doesNotContain("*");
    assertThat(config.getAllowCredentials()).isTrue();
    assertThat(config.checkOrigin("https://evil.example")).isNull();
  }

  @Test
  void defaultAllowlistAdmitsSellerCenterOnly() {
    List<String> defaults = List.of(SecurityConfig.DEFAULT_ALLOWED_ORIGINS.split(","));
    CorsConfiguration config = corsFor(defaults);

    assertThat(config.checkOrigin("https://seller.kovilstyle.com")).isNotNull();
    assertThat(config.checkOrigin("https://seller.kovilstyle.com.evil.example")).isNull();
  }

  private static CorsConfiguration corsFor(List<String> origins) {
    var request = new MockHttpServletRequest("GET", "/v1/me");
    request.addHeader(HttpHeaders.ORIGIN, "https://kovilstyle.com");
    UrlBasedCorsConfigurationSource source =
        (UrlBasedCorsConfigurationSource) SecurityConfig.corsSource(origins);
    return source.getCorsConfiguration(request);
  }
}
