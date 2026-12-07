package com.kovil.user.api;

import com.kovil.shared.security.Principals;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserDtos.UserStatusUpdate;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/users")
public class AdminUserController {

  private final UserAccounts accounts;

  public AdminUserController(UserAccounts accounts) {
    this.accounts = accounts;
  }

  @PatchMapping("/{id}/status")
  @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
  public ResponseEntity<Void> setStatus(
      @PathVariable UUID id,
      @AuthenticationPrincipal Jwt jwt,
      @Valid @RequestBody UserStatusUpdate body) {
    accounts.changeStatus(
        Principals.publicId(jwt), Principals.hasRole(jwt, Role.DEVELOPER), id, body.status());
    return ResponseEntity.noContent().build();
  }
}
