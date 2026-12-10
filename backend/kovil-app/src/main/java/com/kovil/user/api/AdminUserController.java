package com.kovil.user.api;

import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.shared.security.Principals;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import com.kovil.user.api.UserDtos.ContactReveal;
import com.kovil.user.api.UserDtos.PiiRevealRequest;
import com.kovil.user.api.UserDtos.UserStatusUpdate;
import com.kovil.user.api.UserLookupDtos.AdminUserDto;
import com.kovil.user.api.UserLookupDtos.SupportUserView;
import com.kovil.user.api.UserLookupDtos.UserSearchHit;
import jakarta.validation.Valid;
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

  /** Staff roles only, and the support permission: a customer never gets support data. */
  private static final String SUPPORT_READ =
      "hasAnyRole('ADMIN','DEVELOPER','STAFF') and hasAuthority('"
          + Permissions.ADMIN_SUPPORT_READ
          + "')";

  private final UserAccounts accounts;
  private final PiiRevealService piiReveal;

  private final UserLookupService lookup;

  public AdminUserController(
      UserAccounts accounts, PiiRevealService piiReveal, UserLookupService lookup) {
    this.accounts = accounts;
    this.piiReveal = piiReveal;
    this.lookup = lookup;
  }

  /** Masked console accounts (ADMIN and DEVELOPER). */
  @GetMapping
  @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
  public CursorPage<AdminUserDto> accounts(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return lookup.staffAccounts(q, cursor, Limit.clamp(limit));
  }

  /**
   * Support search by id, exact email or phone, or name. Masked; at least two characters;
   * rate-limited.
   */
  @GetMapping("/search")
  @PreAuthorize(SUPPORT_READ)
  public CursorPage<UserSearchHit> search(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit,
      Authentication authentication) {
    return lookup.search(Actor.from(authentication), q, cursor, Limit.clamp(limit));
  }

  /**
   * Masked profile with recent orders, tickets, sanctions and consents. Every call is audit-logged.
   */
  @GetMapping("/{id}/support-view")
  @PreAuthorize(SUPPORT_READ)
  public SupportUserView supportView(@PathVariable UUID id, Authentication authentication) {
    return lookup.supportView(Actor.from(authentication), id);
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
