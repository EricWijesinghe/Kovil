package com.kovil.system.ops;

import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.system.ops.MaintenancePolicy.Block;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Maintenance, read-only and hard-floor gate. Must run after the bearer-token filter so roles are
 * known. Not a bean: the auth SecurityConfig adds it with addFilterAfter (see wiring doc).
 */
public class MaintenanceFilter extends OncePerRequestFilter {

  static final String PLATFORM_HEADER = "X-Client-Platform";
  static final String VERSION_HEADER = "X-Client-Version";
  static final String CODE_MAINTENANCE = "MAINTENANCE";
  static final String CODE_READ_ONLY = "READ_ONLY";
  static final String CODE_UPDATE_REQUIRED = "UPDATE_REQUIRED";

  private static final List<String> EXEMPT_PREFIXES =
      List.of(
          "/v1/health",
          "/v1/config/ops",
          "/v1/config/app-version",
          "/v1/auth/",
          "/v1/admin/auth/",
          "/.well-known/",
          "/actuator/");
  private static final JsonMapper JSON = JsonMapper.shared();

  private final OpsSettingsReader reader;

  public MaintenanceFilter(OpsSettingsReader reader) {
    this.reader = reader;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getRequestURI();
    return EXEMPT_PREFIXES.stream().anyMatch(path::startsWith);
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String platform = request.getHeader(PLATFORM_HEADER);
    String version = request.getHeader(VERSION_HEADER);
    OpsSettings settings = reader.current();
    Block block =
        MaintenancePolicy.decide(
            settings, callerRoles(), request.getMethod(), platform, version == null ? "" : version);
    if (block == Block.NONE) {
      chain.doFilter(request, response);
      return;
    }
    writeBlock(response, block, settings);
  }

  private static Set<Role> callerRoles() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (!(auth instanceof JwtAuthenticationToken)) {
      return Set.of();
    }
    return Actor.from(auth).roles();
  }

  private static void writeBlock(HttpServletResponse response, Block block, OpsSettings settings)
      throws IOException {
    HttpStatus status =
        block == Block.UPDATE_REQUIRED
            ? HttpStatus.UPGRADE_REQUIRED
            : HttpStatus.SERVICE_UNAVAILABLE;
    String code =
        switch (block) {
          case MAINTENANCE -> CODE_MAINTENANCE;
          case READ_ONLY -> CODE_READ_ONLY;
          default -> CODE_UPDATE_REQUIRED;
        };
    String detail =
        block == Block.UPDATE_REQUIRED || settings.maintenanceMessage().isBlank()
            ? status.getReasonPhrase()
            : settings.maintenanceMessage();
    response.setStatus(status.value());
    response.setContentType("application/problem+json");
    response.setCharacterEncoding("UTF-8");
    response
        .getWriter()
        .write(
            JSON.writeValueAsString(
                Map.of(
                    "type",
                    "about:blank",
                    "title",
                    status.getReasonPhrase(),
                    "status",
                    status.value(),
                    "code",
                    code,
                    "detail",
                    detail)));
  }
}
