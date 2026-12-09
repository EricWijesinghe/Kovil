package com.kovil.rbac.api;

import com.kovil.rbac.RoleService;
import com.kovil.rbac.StaffPreset;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.shared.web.RequestParams;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/users/{id}")
class RoleController {

  private static final String GRANT = "hasAuthority('" + Permissions.ROLE_GRANT + "')";

  private final RoleService service;

  RoleController(RoleService service) {
    this.service = service;
  }

  @PostMapping("/roles")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(GRANT)
  void grant(Authentication authentication, @PathVariable UUID id, @RequestBody RoleGrant body) {
    service.grant(
        Actor.from(authentication), id, RequestParams.required(body.role(), "role required"));
  }

  /** Atomic swap of the user's role (one transaction, one audit row). */
  @PutMapping("/role")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(GRANT)
  void replace(Authentication authentication, @PathVariable UUID id, @RequestBody RoleGrant body) {
    Role next = RequestParams.required(body.role(), "role required");
    Optional<StaffPreset> preset = parsePreset(body.staffPreset());
    if (preset.isPresent() && next != Role.STAFF) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "staffPreset needs role STAFF");
    }
    service.replace(Actor.from(authentication), id, next, preset);
  }

  @DeleteMapping("/roles/{role}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(GRANT)
  void revoke(Authentication authentication, @PathVariable UUID id, @PathVariable Role role) {
    service.revoke(Actor.from(authentication), id, role);
  }

  /** staffPreset is optional: REVIEW or CS, only with role STAFF. Absent clears the preset. */
  record RoleGrant(Role role, String staffPreset) {}

  private static Optional<StaffPreset> parsePreset(String value) {
    try {
      return StaffPreset.parse(value);
    } catch (IllegalArgumentException e) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "unknown staffPreset");
    }
  }
}
