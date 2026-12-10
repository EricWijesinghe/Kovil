package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.shared.security.Role;
import com.kovil.testing.PostgresIntegrationTest;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * POST /v1/orders is limited per buyer (order.place, 10 per minute): the 11th request in a window
 * is refused with 429 RATE_LIMITED and Retry-After, before any checkout work runs.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class OrderRateLimitIT extends PostgresIntegrationTest {

  private static final SecureRandom RANDOM = new SecureRandom();
  private static final int PLACE_BUDGET = 10;

  @Autowired private MockMvc mvc;
  @Autowired private UserAccounts accounts;
  @Autowired private TokenService tokens;

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("kovil.auth.jwt-jwk", OrderRateLimitIT::jwk);
    registry.add("kovil.crypto.data-key", OrderRateLimitIT::randomKey);
    registry.add("kovil.crypto.blind-index-key", OrderRateLimitIT::randomKey);
  }

  @Test
  void placingOrdersIsRefusedWithRetryAfterAfterTheBudgetIsSpent() throws Exception {
    UserAccount user = accounts.createCustomer("place-limit@example.com", null, "Park", "ko");
    String bearer =
        "Bearer "
            + tokens.issueAccess(
                user.publicId(), List.of(Role.CUSTOMER), UUID.randomUUID(), Audience.CUSTOMER);

    for (int i = 0; i < PLACE_BUDGET; i++) {
      MvcResult result = place(bearer);
      assertThat(result.getResponse().getStatus()).as("request %s", i + 1).isNotEqualTo(429);
    }

    mvc.perform(placeRequest(bearer))
        .andExpect(status().isTooManyRequests())
        .andExpect(header().exists("Retry-After"));
  }

  private MvcResult place(String bearer) throws Exception {
    return mvc.perform(placeRequest(bearer)).andReturn();
  }

  private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
      placeRequest(String bearer) {
    return post("/v1/orders")
        .header(AUTHORIZATION, bearer)
        .header("Idempotency-Key", UUID.randomUUID().toString())
        .contentType(APPLICATION_JSON)
        .content("{}");
  }

  private static String jwk() {
    try {
      return new ECKeyGenerator(Curve.P_256).keyID("test-key").generate().toJSONString();
    } catch (JOSEException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String randomKey() {
    byte[] key = new byte[32];
    RANDOM.nextBytes(key);
    return Base64.getEncoder().encodeToString(key);
  }
}
