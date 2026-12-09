package com.kovil.user.api;

import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.shared.security.Principals;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.user.api.SupportLookupDtos.SupportUserView;
import com.kovil.user.api.SupportLookupDtos.UserSearchHit;
import com.kovil.user.api.UserDtos.ContactReveal;
import com.kovil.user.api.UserDtos.PiiRevealRequest;
import com.kovil.user.api.UserDtos.UserStatusUpdate;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/users")
public class AdminUserController {

  private static final String PII_REVEAL = "hasAuthority('" + Permissions.PII_REVEAL + "')";

  private static final String SUPPORT_READ = "hasAnyRole('DEVELOPER','ADMIN','STAFF')";

  private final UserAccounts accounts;
  private final PiiRevealService piiReveal;
  private final SupportLookupService support;

  public AdminUserController(
      UserAccounts accounts, PiiRevealService piiReveal, SupportLookupService support) {
    this.accounts = accounts;
    this.piiReveal = piiReveal;
    this.support = support;
  }

  /** Masked member search for support. Name substring, or exact email or E.164 phone. */
  @GetMapping("/search")
  @PreAuthorize(SUPPORT_READ)
  public List<UserSearchHit> search(
      @RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "20") int limit) {
    return support.search(q, limit);
  }

  /** Masked support view: contacts, roles, recent orders, tickets, sanctions and consents. */
  @GetMapping("/{id}/support-view")
  @PreAuthorize(SUPPORT_READ)
  public SupportUserView supportView(@PathVariable UUID id) {
    return support.view(id);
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

  /** Support PII reveal: needs support:pii:reveal, a fresh step-up token and a reason. Audited. */
  @PostMapping("/{id}/pii-reveal")
  @PreAuthorize(PII_REVEAL)
  public ContactReveal revealContacts(
      Authentication authentication,
      @PathVariable UUID id,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @Valid @RequestBody PiiRevealRequest body) {
    Actor actor = Actor.from(authentication);
    return piiReveal.reveal(actor, id, body.reason(), stepUpToken);
  }
}
