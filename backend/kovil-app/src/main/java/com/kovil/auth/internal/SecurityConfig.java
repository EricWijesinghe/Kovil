package com.kovil.auth.internal;

import com.kovil.shared.security.Role;
import java.util.Collection;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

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
    "/.well-known/jwks.json",
    "/v1/auth/password/sign-up",
    "/v1/auth/password/sign-in",
    "/v1/auth/otp/email",
    "/v1/auth/otp/phone",
    "/v1/auth/otp/verify",
    "/v1/auth/refresh",
    "/v1/auth/passkeys/assertion",
    "/v1/admin/auth/challenge",
    "/v1/admin/auth/passkey",
    "/v1/admin/auth/totp"
  };

  /**
   * Anonymous read-only routes (catalog, ads serving, CMS). GET only, so writes stay authenticated.
   */
  static final String[] PUBLIC_GET_ROUTES = {
    "/v1/categories",
    "/v1/categories/*/products",
    "/v1/products",
    "/v1/products/*",
    "/v1/ads/serve",
    "/v1/content/*",
    "/v1/content/*/*",
    "/v1/products/*/reviews",
    "/v1/products/*/review-summary",
    "/v1/payments/fail"
  };

  /**
   * Anonymous POST routes with their own abuse controls (ad events are rate-limited and deduped).
   */
  static final String[] PUBLIC_POST_ROUTES = {"/v1/ads/events", "/v1/webhooks/toss"};

  @Bean
  SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
    // CSRF is off: no cookie-based auth on these routes; every call carries a bearer token.
    http.csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(PUBLIC_ROUTES)
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, PUBLIC_GET_ROUTES)
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, PUBLIC_POST_ROUTES)
                    .permitAll()
                    .anyRequest()
                    .authenticated())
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
            oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter())));
    return http.build();
  }

  static JwtAuthenticationConverter jwtConverter() {
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::authorities);
    return converter;
  }

  static Collection<GrantedAuthority> authorities(Jwt jwt) {
    List<String> roles = jwt.getClaimAsStringList("roles");
    if (roles == null) {
      return List.of();
    }
    return roles.stream()
        .map(Role::valueOf)
        .map(r -> new SimpleGrantedAuthority("ROLE_" + r.name()))
        .map(GrantedAuthority.class::cast)
        .toList();
  }
}
