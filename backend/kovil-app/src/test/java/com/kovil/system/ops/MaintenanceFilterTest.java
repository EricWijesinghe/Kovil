package com.kovil.system.ops;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class MaintenanceFilterTest {

  private final OpsSettingsReader reader = mock(OpsSettingsReader.class);
  private final MaintenanceFilter filter = new MaintenanceFilter(reader);

  @AfterEach
  void clearContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void anonymousRequestGets503WhileMaintenanceIsOn() throws Exception {
    when(reader.current()).thenReturn(maintenance(true, "[\"DEVELOPER\"]"));
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain chain = new MockFilterChain();

    filter.doFilter(request("/v1/orders", "GET"), response, chain);

    assertThat(response.getStatus()).isEqualTo(503);
    assertThat(response.getContentAsString()).contains("\"code\":\"MAINTENANCE\"");
    assertThat(chain.getRequest()).isNull();
  }

  @Test
  void allowedRoleReachesTheChain() throws Exception {
    when(reader.current()).thenReturn(maintenance(true, "[\"ADMIN\"]"));
    authenticate("42", "ROLE_ADMIN");
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain chain = new MockFilterChain();

    filter.doFilter(request("/v1/orders", "POST"), response, chain);

    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(chain.getRequest()).isNotNull();
  }

  @Test
  void nonAllowedAuthenticatedRoleIsBlocked() throws Exception {
    when(reader.current()).thenReturn(maintenance(true, "[\"ADMIN\"]"));
    authenticate("7", "ROLE_CUSTOMER");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request("/v1/orders", "GET"), response, new MockFilterChain());

    assertThat(response.getStatus()).isEqualTo(503);
  }

  @Test
  void healthAndPublicConfigAreExemptDuringMaintenance() throws Exception {
    when(reader.current()).thenReturn(maintenance(true, "[]"));
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain chain = new MockFilterChain();

    filter.doFilter(request("/v1/config/ops", "GET"), response, chain);

    assertThat(response.getStatus()).isEqualTo(200);
    verify(reader, never()).current();
  }

  @Test
  void oldClientGets426WhenHardFloorIsSet() throws Exception {
    when(reader.current()).thenReturn(hardFloor("1.9.0"));
    MockHttpServletRequest request = request("/v1/orders", "GET");
    request.addHeader(MaintenanceFilter.PLATFORM_HEADER, "customer_ios");
    request.addHeader(MaintenanceFilter.VERSION_HEADER, "1.8.4");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, new MockFilterChain());

    assertThat(response.getStatus()).isEqualTo(426);
    assertThat(response.getContentAsString()).contains("UPDATE_REQUIRED");
  }

  private static MockHttpServletRequest request(String uri, String method) {
    MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
    return request;
  }

  private static void authenticate(String subject, String authority) {
    Jwt jwt =
        new Jwt(
            "token",
            Instant.now(),
            Instant.now().plusSeconds(60),
            Map.of("alg", "none"),
            Map.of("sub", subject));
    SecurityContextHolder.getContext()
        .setAuthentication(
            new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority(authority))));
  }

  private static OpsSettings maintenance(boolean on, String allowRoles) {
    return OpsSettings.from(
        Map.of(
            OpsKeys.MAINTENANCE_ON, json(Boolean.toString(on)),
            OpsKeys.MAINTENANCE_ALLOW_ROLES, json(allowRoles)));
  }

  private static OpsSettings hardFloor(String floor) {
    return OpsSettings.from(
        Map.of(
            OpsKeys.MIN_VERSION_PREFIX + "customer_ios",
            json("\"" + floor + "\""),
            OpsKeys.FORCE_UPDATE_MODE,
            json("\"hard\"")));
  }

  private static JsonNode json(String raw) {
    return JsonMapper.shared().readTree(raw);
  }
}
