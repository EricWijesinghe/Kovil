package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
 * Real access JWT (sub = public UUID) through the full filter chain. Regression for the 500 where
 * Actor parsed the UUID as a BIGINT.
 */
// Own context: release it after the class so the shared money-flow contexts keep their heap.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class JwtPrincipalFlowIT extends PostgresIntegrationTest {

  private static final SecureRandom RANDOM = new SecureRandom();

  @Autowired private MockMvc mvc;
  @Autowired private UserAccounts accounts;
  @Autowired private TokenService tokens;

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("kovil.auth.jwt-jwk", JwtPrincipalFlowIT::jwk);
    registry.add("kovil.crypto.data-key", JwtPrincipalFlowIT::randomKey);
    registry.add("kovil.crypto.blind-index-key", JwtPrincipalFlowIT::randomKey);
  }

  @Test
  void customerTokenReachesCartOrdersAndSellerApplication() throws Exception {
    UserAccount user = accounts.createCustomer("buyer@example.com", null, "Kim", "ko");
    String bearer =
        "Bearer "
            + tokens.issueAccess(
                user.publicId(), List.of(Role.CUSTOMER), UUID.randomUUID(), Audience.CUSTOMER);

    assertNotServerError(mvc.perform(get("/v1/cart").header(AUTHORIZATION, bearer)).andReturn());
    assertNotServerError(
        mvc.perform(
                post("/v1/orders")
                    .header(AUTHORIZATION, bearer)
                    .contentType(APPLICATION_JSON)
                    .content("{}"))
            .andReturn());
    assertNotServerError(
        mvc.perform(
                post("/v1/seller-applications")
                    .header(AUTHORIZATION, bearer)
                    .contentType(APPLICATION_JSON)
                    .content("{}"))
            .andReturn());
  }

  @Test
  void feedHomeIsPublicForGuests() throws Exception {
    mvc.perform(get("/v1/feed/home")).andExpect(status().isOk());
  }

  @Test
  void feedHomeWithMemberTokenIsPersonalisedNotRejected() throws Exception {
    UserAccount user = accounts.createCustomer("feed-member@example.com", null, "Lee", "ko");
    String bearer =
        "Bearer "
            + tokens.issueAccess(
                user.publicId(), List.of(Role.CUSTOMER), UUID.randomUUID(), Audience.CUSTOMER);
    assertNotServerError(
        mvc.perform(get("/v1/feed/home").header(AUTHORIZATION, bearer)).andReturn());
    mvc.perform(get("/v1/feed/home").header(AUTHORIZATION, bearer)).andExpect(status().isOk());
  }

  private static void assertNotServerError(MvcResult result) {
    assertThat(result.getResponse().getStatus()).isLessThan(500).isNotEqualTo(401);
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
