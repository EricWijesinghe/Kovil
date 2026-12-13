package com.kovil.rbac.api;

import com.kovil.rbac.RolePermissionService;
import com.kovil.shared.security.Actor;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The caller's expanded permissions, for console and customer UI gating. Server checks still apply.
 */
@RestController
@RequestMapping("/v1/me/permissions")
public class MePermissionsController {

  private final RolePermissionService permissions;

  public MePermissionsController(RolePermissionService permissions) {
    this.permissions = permissions;
  }

  public record MyPermissions(List<String> roles, List<String> permissions) {}

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public MyPermissions mine(Authentication authentication) {
    Actor actor = Actor.from(authentication);
    List<String> roles = actor.roles().stream().map(Enum::name).sorted().toList();
    List<String> codes =
        permissions.permissionsFor(actor.roles(), actor.userId()).stream().sorted().toList();
    return new MyPermissions(roles, codes);
  }
}
