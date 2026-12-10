package com.kovil.auth.internal;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.RolePermissionService;
import com.kovil.seller.api.SellerTermsController;
import com.kovil.seller.internal.SellerTermsService;
import com.kovil.shared.security.Role;
import com.kovil.user.api.AdminUserController;
import com.kovil.user.api.MeController;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = {MeController.class, AdminUserController.class, SellerTermsController.class})
@Import({SecurityConfig.class, JwtConfig.class})
class SecurityWebTest {

  private static final String JWK = jwk();
  private static final String KEY32 = Base64.getEncoder().encodeToString(new byte[32]);

  @Autowired private MockMvc mvc;
  @MockitoBean private UserAccounts accounts;
  @MockitoBean private RolePermissionService perms;
  @MockitoBean private com.kovil.user.api.PiiRevealService piiReveal;
  @MockitoBean private com.kovil.user.api.UserLookupService userLookup;
  @MockitoBean private SellerTermsService sellerTerms;

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("kovil.auth.jwt-jwk", () -> JWK);
    registry.add("kovil.crypto.data-key", () -> KEY32);
    registry.add("kovil.crypto.blind-index-key", () -> KEY32);
  }

  @Test
  void profileWithoutTokenIsProblemJson401() throws Exception {
    mvc.perform(get("/v1/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
  }

  @Test
  void sellerTermsConsentWithoutTokenIsProblemJson401() throws Exception {
    mvc.perform(get("/v1/seller/terms/consent"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
  }

  @Test
  void profileReturnsCallersOwnAccount() throws Exception {
    UUID id = UUID.randomUUID();
    when(accounts.require(id))
        .thenReturn(
            new UserAccount(1L, id, "Kim", "ko-KR", UserStatus.ACTIVE, Set.of(Role.CUSTOMER)));

    mvc.perform(get("/v1/me").with(jwt().jwt(j -> j.subject(id.toString()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Kim"))
        .andExpect(jsonPath("$.roles[0]").value("CUSTOMER"));
  }

  @Test
  void statusChangeForbiddenForCustomer() throws Exception {
    mvc.perform(
            patch("/v1/admin/users/{id}/status", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"LOCKED\"}")
                .with(
                    jwt()
                        .jwt(j -> j.subject(UUID.randomUUID().toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("AUTH_FORBIDDEN"));
  }

  @Test
  void statusChangeAllowedForAdmin() throws Exception {
    mvc.perform(
            patch("/v1/admin/users/{id}/status", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"LOCKED\"}")
                .with(
                    jwt()
                        .jwt(j -> j.subject(UUID.randomUUID().toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
        .andExpect(status().isNoContent());
  }

  @Test
  void sellerIsRefusedOnConsoleRoute() throws Exception {
    mvc.perform(
            patch("/v1/admin/users/{id}/status", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"LOCKED\"}")
                .with(
                    jwt()
                        .jwt(j -> j.subject(UUID.randomUUID().toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_SELLER"))))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("AUTH_FORBIDDEN"));
  }

  @Test
  void invalidStatusValueIsValidationFailure() throws Exception {
    mvc.perform(
            patch("/v1/admin/users/{id}/status", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"NOPE\"}")
                .with(
                    jwt()
                        .jwt(j -> j.subject(UUID.randomUUID().toString()))
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  private static String jwk() {
    try {
      ECKey key = new ECKeyGenerator(Curve.P_256).keyID("test-key").generate();
      return key.toJSONString();
    } catch (com.nimbusds.jose.JOSEException e) {
      throw new IllegalStateException(e);
    }
  }
}
