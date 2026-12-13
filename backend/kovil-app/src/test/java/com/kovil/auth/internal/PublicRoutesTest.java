package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPatternParser;

/** Guards the anonymous route lists: public reads must match, private areas must never. */
class PublicRoutesTest {

  private static boolean matches(String[] patterns, String path) {
    PathContainer container = PathContainer.parsePath(path);
    return Arrays.stream(patterns)
        .anyMatch(p -> PathPatternParser.defaultInstance.parse(p).matches(container));
  }

  @Test
  void catalogAndContentReadsArePublic() {
    String[] get = SecurityConfig.PUBLIC_GET_ROUTES;
    assertThat(matches(get, "/v1/products")).isTrue();
    assertThat(matches(get, "/v1/products/0191d2c4-7b1e-7000-8000-000000000001")).isTrue();
    assertThat(matches(get, "/v1/categories/tops/products")).isTrue();
    assertThat(matches(get, "/v1/content/blog/hello")).isTrue();
  }

  @Test
  void productReviewReadsArePublic() {
    String[] get = SecurityConfig.PUBLIC_GET_ROUTES;
    String product = "/v1/products/0191d2c4-7b1e-7000-8000-000000000001";
    assertThat(matches(get, product + "/reviews")).isTrue();
    assertThat(matches(get, product + "/review-summary")).isTrue();
  }

  @Test
  void browseReadsForGuestsArePublic() {
    String[] get = SecurityConfig.PUBLIC_GET_ROUTES;
    String product = "/v1/products/0191d2c4-7b1e-7000-8000-000000000001";
    assertThat(matches(get, "/v1/feed/home")).isTrue();
    assertThat(matches(get, product + "/related")).isTrue();
    assertThat(matches(get, "/v1/bundles/0191d2c4-7b1e-7000-8000-000000000002")).isTrue();
    assertThat(matches(get, "/v1/deals")).isTrue();
  }

  @Test
  void legalTextsArePublicForSignupAndSellerTerms() {
    String[] get = SecurityConfig.PUBLIC_GET_ROUTES;
    assertThat(matches(get, "/v1/legal/documents/current")).isTrue();
    assertThat(matches(get, "/v1/me/privacy/consents")).isFalse();
  }

  @Test
  void personalFeedRoutesStayPrivate() {
    assertThat(matches(SecurityConfig.PUBLIC_GET_ROUTES, "/v1/me/likes")).isFalse();
    assertThat(matches(SecurityConfig.PUBLIC_GET_ROUTES, "/v1/community/posts/mine")).isFalse();
  }

  @Test
  void onlyHealthOfTheActuatorIsAnonymous() {
    assertThat(matches(SecurityConfig.PUBLIC_ROUTES, "/actuator/health")).isTrue();
    assertThat(matches(SecurityConfig.PUBLIC_ROUTES, "/actuator/health/readiness")).isTrue();
    assertThat(matches(SecurityConfig.PUBLIC_ROUTES, "/actuator/env")).isFalse();
    assertThat(matches(SecurityConfig.PUBLIC_ROUTES, "/actuator/metrics")).isFalse();
  }

  @Test
  void privateAreasAreNeverAnonymous() {
    for (String path :
        new String[] {
          "/v1/seller/products", "/v1/admin/products/review", "/v1/me", "/v1/admin/settings"
        }) {
      assertThat(matches(SecurityConfig.PUBLIC_GET_ROUTES, path)).as(path).isFalse();
      assertThat(matches(SecurityConfig.PUBLIC_POST_ROUTES, path)).as(path).isFalse();
      assertThat(matches(SecurityConfig.PUBLIC_ROUTES, path)).as(path).isFalse();
    }
  }
}
