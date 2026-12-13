package com.kovil.auth.internal;

import com.kovil.rbac.RolePermissionService;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserAccounts;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthenticatedAuthorizationManager;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Stateless bearer-token API. Public routes are listed explicitly; everything else requires a valid
 * token. Method-level @PreAuthorize adds role checks on top.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig {

  static final String[] PUBLIC_ROUTES = {
    "/v1/health",
    // Health for the load balancer and CI smoke; show-details stays never.
    "/actuator/health",
    "/actuator/health/**",
    "/.well-known/jwks.json",
    "/v1/auth/password/sign-up",
    "/v1/auth/password/sign-in",
    "/v1/auth/password/verify-email/confirm",
    "/v1/auth/password/reset",
    "/v1/auth/password/reset/confirm",
    "/v1/auth/otp/email",
    "/v1/auth/otp/phone",
    "/v1/auth/otp/verify",
    "/v1/auth/refresh",
    "/v1/auth/sign-in-options",
    "/v1/auth/kakao/sign-in",
    "/v1/auth/google/sign-in",
    "/v1/auth/apple/sign-in",
    "/v1/auth/passkeys/assertion",
    "/v1/auth/passkeys/assertion/options",
    "/v1/admin/auth/challenge",
    "/v1/admin/auth/passkey",
    "/v1/admin/auth/totp",
    // Cookie-only: the HttpOnly staff refresh cookie is the credential (see StaffSessionCookies).
    "/v1/admin/auth/refresh"
  };

  /** Anonymous read-only routes (catalog, CMS). GET only, so writes stay authenticated. */
  static final String[] PUBLIC_GET_ROUTES = {
    "/v1/categories",
    "/v1/categories/*/products",
    "/v1/products",
    "/v1/products/*",
    "/v1/content/*",
    "/v1/content/*/*",
    "/v1/products/*/reviews",
    "/v1/products/*/review-summary",
    "/v1/products/*/questions",
    "/v1/products/*/related",
    "/v1/bundles/*",
    "/v1/deals",
    "/v1/config/public",
    "/v1/config/stream",
    "/v1/payments/fail",
    "/v1/recently-viewed/products",
    "/v1/feed/home",
    "/v1/me/privacy/documents/current",
    "/v1/legal/documents/current",
    "/v1/me/privacy/exports/*/download"
  };

  /**
   * Anonymous POST routes with their own abuse controls (analytics events are rate-limited and
   * deduped).
   */
  static final String[] PUBLIC_POST_ROUTES = {
    "/v1/analytics/events", "/v1/webhooks/toss", "/v1/notify/unsubscribe", "/v1/notify/ses/events"
  };

  /** Console API. Method-level @PreAuthorize adds narrower checks on top. */
  static final String ADMIN_ROUTES = "/v1/admin/**";

  /**
   * Exact-origin CORS defaults; seller.kovilstyle.com is the separate PC seller center
   * (apps/seller).
   */
  static final String DEFAULT_ALLOWED_ORIGINS =
      "https://kovilstyle.com,https://www.kovilstyle.com,https://app.kovilstyle.com,"
          + "https://console.kovilstyle.com,https://seller.kovilstyle.com";

  static final String[] ADMIN_ROLES = {"DEVELOPER", "ADMIN", "FINANCE", "STAFF"};

  /** Sole authority of an enrollment-only token (ADR-063 bootstrap); it carries no role. */
  static final String ENROLL_AUTHORITY = "SCOPE_" + TokenService.ENROLL_SCOPE;

  /** The only routes an enrollment-only token may call, besides logout. */
  static final String[] ENROLL_ROUTES = {"/v1/admin/mfa/totp/setup", "/v1/admin/mfa/totp/confirm"};

  static final String LOGOUT_ROUTE = "/v1/auth/logout";

  private static final AuthorizationManager<RequestAuthorizationContext> NOT_ENROLLMENT =
      AuthorizationManagers.not(AuthorityAuthorizationManager.hasAuthority(ENROLL_AUTHORITY));

  @Bean
  SecurityFilterChain apiFilterChain(
      HttpSecurity http,
      UserAccounts accounts,
      RolePermissionService perms,
      @Value("${kovil.cors.allowed-origins:" + DEFAULT_ALLOWED_ORIGINS + "}")
          List<String> allowedOrigins)
      throws Exception {
    // CSRF is off: no cookie-based auth on these routes; every call carries a bearer token.
    http.cors(cors -> cors.configurationSource(corsSource(allowedOrigins)))
        .csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                // Enrollment-only tokens reach TOTP setup/confirm and logout; every other
                // matcher refuses them.
                auth.requestMatchers(HttpMethod.POST, ENROLL_ROUTES)
                    .access(
                        AuthorizationManagers.anyOf(
                            AuthorityAuthorizationManager.hasAnyRole(ADMIN_ROLES),
                            AuthorityAuthorizationManager.hasAuthority(ENROLL_AUTHORITY)))
                    .requestMatchers(HttpMethod.POST, LOGOUT_ROUTE)
                    .authenticated()
                    .requestMatchers(PUBLIC_ROUTES)
                    .access(NOT_ENROLLMENT)
                    .requestMatchers(HttpMethod.GET, PUBLIC_GET_ROUTES)
                    .access(NOT_ENROLLMENT)
                    .requestMatchers(HttpMethod.POST, PUBLIC_POST_ROUTES)
                    .access(NOT_ENROLLMENT)
                    // Console surface: SELLER and CUSTOMER are refused here, before any controller
                    // runs.
                    .requestMatchers(ADMIN_ROUTES)
                    .hasAnyRole(ADMIN_ROLES)
                    .anyRequest()
                    .access(
                        AuthorizationManagers.allOf(
                            AuthenticatedAuthorizationManager.authenticated(), NOT_ENROLLMENT)))
        .exceptionHandling(
            ex ->
                ex.authenticationEntryPoint(
                        (req, res, e) ->
                            ProblemWriter.write(
                                res,
                                HttpStatus.UNAUTHORIZED,
                                "AUTH_REQUIRED",
                                "Authentication required"))
                    .accessDeniedHandler(
                        (req, res, e) ->
                            ProblemWriter.write(
                                res, HttpStatus.FORBIDDEN, "AUTH_FORBIDDEN", "Forbidden")))
        .oauth2ResourceServer(
            oauth ->
                oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter(accounts, perms))));
    return http.build();
  }

  /**
   * Browser CORS allowlist: exact origins only (never a wildcard). Credentials are allowed so the
   * console can send the HttpOnly staff refresh cookie; the cookie is SameSite=Strict.
   */
  static CorsConfigurationSource corsSource(List<String> allowedOrigins) {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(allowedOrigins);
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(
        List.of(
            "Authorization",
            "Content-Type",
            "Idempotency-Key",
            // ADR-063 owner setup code, sent once by the console on email-code verify.
            "X-Developer-Bootstrap-Token"));
    config.setAllowCredentials(true);
    config.setMaxAge(600L);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
  }

  static SubjectPrincipalConverter jwtConverter(
      UserAccounts accounts, RolePermissionService perms) {
    return new SubjectPrincipalConverter(accounts, perms);
  }

  /**
   * ROLE_* per role claim, plus every permission those roles hold (ADR-018). An enrollment-only
   * token gets {@link #ENROLL_AUTHORITY} and nothing else.
   */
  static Collection<GrantedAuthority> authorities(
      Jwt jwt, RolePermissionService perms, long userId) {
    if (TokenService.ENROLL_SCOPE.equals(jwt.getClaimAsString(TokenService.SCOPE_CLAIM))) {
      return List.of(new SimpleGrantedAuthority(ENROLL_AUTHORITY));
    }
    List<String> claim = jwt.getClaimAsStringList("roles");
    if (claim == null) {
      return List.of();
    }
    List<Role> roles = claim.stream().map(Role::valueOf).toList();
    List<GrantedAuthority> out = new ArrayList<>();
    for (Role role : roles) {
      out.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
    for (String permission : perms.permissionsFor(roles, userId)) {
      out.add(new SimpleGrantedAuthority(permission));
    }
    return out;
  }
}
