package com.kovil.auth.api;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.StaffLoginService;
import com.kovil.shared.security.Principals;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin")
public class AdminMeController {

  private final StaffLoginService staff;

  public AdminMeController(StaffLoginService staff) {
    this.staff = staff;
  }

  @GetMapping("/me")
  @PreAuthorize("hasAnyRole('DEVELOPER','ADMIN','STAFF')")
  public AuthDtos.AdminMe me(@AuthenticationPrincipal Jwt jwt) {
    return staff.adminMe(Principals.publicId(jwt));
  }
}
