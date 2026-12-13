package com.kovil.rbac.api;

import com.kovil.rbac.PendingInvitation;
import com.kovil.rbac.SellerAccess;
import com.kovil.rbac.SellerStaffMember;
import com.kovil.rbac.SellerStaffRole;
import com.kovil.rbac.SellerStaffService;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Seller staff accounts (S-04). Callers are authenticated here; every seller permission check runs
 * in SellerStaffService through SellerAccess, never on JWT roles (staff hold no SELLER role).
 */
@RestController
@RequestMapping("/v1/seller/staff")
class SellerStaffController {

  private static final String AUTHENTICATED = "isAuthenticated()";

  private final SellerStaffService staff;
  private final SellerAccess access;

  SellerStaffController(SellerStaffService staff, SellerAccess access) {
    this.staff = staff;
    this.access = access;
  }

  /** The caller's own seller access, so the UI can hide what the caller may not do. */
  @GetMapping("/me")
  @PreAuthorize(AUTHENTICATED)
  Map<String, Object> me(Authentication authentication) {
    long userId = Actor.from(authentication).userId();
    return access
        .resolve(userId)
        .map(
            a ->
                Map.<String, Object>of(
                    "role", a.role(), "permissions", a.permissions().stream().sorted().toList()))
        .orElse(Map.of("role", "NONE", "permissions", List.of()));
  }

  @GetMapping
  @PreAuthorize(AUTHENTICATED)
  List<StaffResponse> list(Authentication authentication) {
    return staff.list(Actor.from(authentication).userId()).stream().map(StaffResponse::of).toList();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(AUTHENTICATED)
  InviteResponse invite(Authentication authentication, @RequestBody InviteRequest body) {
    UUID id =
        staff.invite(
            Actor.from(authentication).userId(), body.phone(), SellerStaffRole.parse(body.role()));
    return new InviteResponse(id);
  }

  @PatchMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(AUTHENTICATED)
  void changeRole(
      Authentication authentication, @PathVariable UUID id, @RequestBody RoleRequest body) {
    staff.changeRole(Actor.from(authentication).userId(), id, SellerStaffRole.parse(body.role()));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(AUTHENTICATED)
  void remove(Authentication authentication, @PathVariable UUID id) {
    staff.remove(Actor.from(authentication).userId(), id);
  }

  /** Invitations addressed to the caller, pending their accept or decline. */
  @GetMapping("/invitations/me")
  @PreAuthorize(AUTHENTICATED)
  List<InvitationResponse> myInvitations(Authentication authentication) {
    return staff.myInvitations(Actor.from(authentication).userId()).stream()
        .map(InvitationResponse::of)
        .toList();
  }

  @PostMapping("/invitations/me/accept")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(AUTHENTICATED)
  void acceptInvitation(Authentication authentication) {
    staff.acceptInvitation(Actor.from(authentication).userId());
  }

  @DeleteMapping("/invitations/me")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(AUTHENTICATED)
  void declineInvitation(Authentication authentication) {
    staff.declineInvitation(Actor.from(authentication).userId());
  }

  record InviteRequest(String phone, String role) {}

  record RoleRequest(String role) {}

  record InviteResponse(UUID id) {}

  record StaffResponse(UUID id, String role, String displayName, String phone, boolean accepted) {
    static StaffResponse of(SellerStaffMember m) {
      return new StaffResponse(
          m.publicId(), m.role().name(), m.displayName(), m.phoneMasked(), m.accepted());
    }
  }

  record InvitationResponse(UUID id, String shopName, String role) {
    static InvitationResponse of(PendingInvitation p) {
      return new InvitationResponse(p.publicId(), p.shopName(), p.role().name());
    }
  }
}
