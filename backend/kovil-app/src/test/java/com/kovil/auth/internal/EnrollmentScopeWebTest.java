package com.kovil.auth.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.auth.api.CustomerAuthController;
import com.kovil.auth.api.StaffMfaController;
import com.kovil.rbac.RolePermissionService;
import com.kovil.shared.security.Role;
import com.kovil.user.api.AdminUserController;
import com.kovil.user.api.MeController;
import com.kovil.user.api.PiiRevealService;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * ADR-063 enrollment-only tokens: TOTP setup/confirm and logout pass; every other route is 403.
 * Authorities come from the production mapping of the token's claims.
 */
@WebMvcTest(
    controllers = {
      StaffMfaController.class,
      CustomerAuthController.class,
      MeController.class,
      AdminUserController.class
    })
@Import({SecurityConfig.class, JwtConfig.class})
class EnrollmentScopeWebTest {

  private static final String KEY32 = Base64.getEncoder().encodeToString(new byte[32]);
  private static final UUID USER = UUID.randomUUID();

  @Autowired private MockMvc mvc;
  @MockitoBean private UserAccounts accounts;
  @MockitoBean private RolePermissionService perms;
  @MockitoBean private PiiRevealService piiReveal;
  @MockitoBean private com.kovil.user.api.UserLookupService userLookup;
  @MockitoBean private StaffMfaService mfa;
  @MockitoBean private PasswordAuthService passwords;
  @MockitoBean private OtpLoginService otp;
  @MockitoBean private SessionService sessions;
  @MockitoBean private KakaoLoginService kakao;
  @MockitoBean private GoogleLoginService google;
  @MockitoBean private AppleLoginService apple;
  @MockitoBean private EmailLinkService links;

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) throws Exception {
    String jwk = new ECKeyGenerator(Curve.P_256).keyID("test-key").generate().toJSONString();
    registry.add("kovil.auth.jwt-jwk", () -> jwk);
    registry.add("kovil.crypto.data-key", () -> KEY32);
    registry.add("kovil.crypto.blind-index-key", () -> KEY32);
  }

  @Test
  void enrollmentTokenMaySetUpAndConfirmTotp() throws Exception {
    when(mfa.start(USER)).thenReturn(new AuthDtos.TotpSetup("secret", "otpauth://totp/x"));
    when(mfa.confirm(USER, "123456")).thenReturn(new AuthDtos.RecoveryCodes(List.of("a")));

    mvc.perform(post("/v1/admin/mfa/totp/setup").with(enrollment())).andExpect(status().isOk());
    mvc.perform(
            post("/v1/admin/mfa/totp/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"123456\"}")
                .with(enrollment()))
        .andExpect(status().isOk());
  }

  @Test
  void staffEnrollmentTokenNeverReachesOtherAdminEndpoints() throws Exception {
    String id = UUID.randomUUID().toString();
    MockHttpServletRequestBuilder[] admin = {
      get("/v1/admin/users"),
      get("/v1/admin/users/{id}", id),
      get("/v1/admin/me"),
      get("/v1/admin/audit"),
      post("/v1/admin/mfa/totp/disable"),
      post("/v1/admin/auth/refresh"),
      post("/v1/admin/auth/challenge").contentType(MediaType.APPLICATION_JSON).content("{}")
    };
    for (MockHttpServletRequestBuilder request : admin) {
      mvc.perform(request.with(enrollment()))
          .andExpect(status().isForbidden())
          .andExpect(jsonPath("$.code").value("AUTH_FORBIDDEN"));
    }
  }

  @Test
  void enrollmentTokenMayLogOut() throws Exception {
    mvc.perform(post("/v1/auth/logout").with(enrollment())).andExpect(status().isNoContent());
  }

  @Test
  void enrollmentTokenIsRefusedEverywhereElse() throws Exception {
    String id = UUID.randomUUID().toString();
    MockHttpServletRequestBuilder[] refused = {
      get("/v1/me"),
      patch("/v1/me").contentType(MediaType.APPLICATION_JSON).content("{}"),
      patch("/v1/admin/users/{id}/status", id)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"status\":\"LOCKED\"}"),
      post("/v1/admin/users/{id}/pii-reveal", id),
      get("/v1/admin/settings"),
      get("/v1/admin/mfa/totp/setup"),
      post("/v1/admin/auth/totp").contentType(MediaType.APPLICATION_JSON).content("{}"),
      post("/v1/auth/otp/verify")
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"email\":\"a@b.co\",\"code\":\"123456\"}"),
      post("/v1/auth/passkeys/options"),
      post("/v1/orders").contentType(MediaType.APPLICATION_JSON).content("{}"),
      get("/v1/products")
    };
    for (MockHttpServletRequestBuilder request : refused) {
      mvc.perform(request.with(enrollment()))
          .andExpect(status().isForbidden())
          .andExpect(jsonPath("$.code").value("AUTH_FORBIDDEN"));
    }
  }

  @Test
  void enrollmentTokenCannotRefresh() throws Exception {
    when(sessions.refresh(any(), any())).thenReturn(new AuthDtos.Session("a", "r", null));

    mvc.perform(
            post("/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"anything\"}")
                .with(enrollment()))
        .andExpect(status().isForbidden());
  }

  @Test
  void customerTokenStillCannotEnrollTotp() throws Exception {
    mvc.perform(post("/v1/admin/mfa/totp/setup").with(role("CUSTOMER")))
        .andExpect(status().isForbidden());
  }

  @Test
  void staffTokenStillEnrollsTotp() throws Exception {
    when(mfa.start(USER)).thenReturn(new AuthDtos.TotpSetup("secret", "otpauth://totp/x"));

    mvc.perform(post("/v1/admin/mfa/totp/setup").with(role("STAFF"))).andExpect(status().isOk());
  }

  @Test
  void customerTokenStillReachesItsOwnRoutes() throws Exception {
    when(accounts.require(USER))
        .thenReturn(
            new UserAccount(1L, USER, "Kim", "ko-KR", UserStatus.ACTIVE, Set.of(Role.CUSTOMER)));

    mvc.perform(get("/v1/me").with(role("CUSTOMER"))).andExpect(status().isOk());
  }

  @Test
  void anonymousStillReachesPublicRefresh() throws Exception {
    when(sessions.refresh(any(), any())).thenReturn(new AuthDtos.Session("a", "r", null));

    mvc.perform(
            post("/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"anything\"}"))
        .andExpect(status().isOk());
  }

  private RequestPostProcessor enrollment() {
    Jwt token =
        Jwt.withTokenValue("enroll")
            .header("alg", "ES256")
            .subject(USER.toString())
            .claim("roles", List.of("CUSTOMER"))
            .claim("sid", UUID.randomUUID().toString())
            .claim("scope", "mfa_enroll")
            .build();
    return jwt().jwt(token).authorities(SecurityConfig.authorities(token, perms, 1L));
  }

  private static RequestPostProcessor role(String role) {
    return jwt()
        .jwt(j -> j.subject(USER.toString()).claim("sid", UUID.randomUUID().toString()))
        .authorities(new SimpleGrantedAuthority("ROLE_" + role));
  }
}
