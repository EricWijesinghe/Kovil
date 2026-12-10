package com.kovil.privacy.api;

import com.kovil.privacy.api.PrivacyDtos.AcceptRequest;
import com.kovil.privacy.api.PrivacyDtos.ConsentStatus;
import com.kovil.privacy.api.PrivacyDtos.DeletionRequest;
import com.kovil.privacy.api.PrivacyDtos.DeletionView;
import com.kovil.privacy.api.PrivacyDtos.DocumentView;
import com.kovil.privacy.api.PrivacyDtos.ExportView;
import com.kovil.privacy.internal.AcceptanceService;
import com.kovil.privacy.internal.DeletionService;
import com.kovil.privacy.internal.ExportService;
import com.kovil.privacy.internal.PolicyService;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Principals;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.user.api.UserAccounts;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer PIPA self-service: consent, deletion and export. Every call acts on the caller's own
 * account.
 */
@RestController
@RequestMapping("/v1/me/privacy")
public class PrivacyController {

  private final UserAccounts accounts;
  private final PolicyService policies;
  private final AcceptanceService acceptances;
  private final DeletionService deletion;
  private final ExportService exports;
  private final StepUpVerifier stepUp;

  public PrivacyController(
      UserAccounts accounts,
      PolicyService policies,
      AcceptanceService acceptances,
      DeletionService deletion,
      ExportService exports,
      StepUpVerifier stepUp) {
    this.accounts = accounts;
    this.policies = policies;
    this.acceptances = acceptances;
    this.deletion = deletion;
    this.exports = exports;
    this.stepUp = stepUp;
  }

  /** Current documents (public, for signup screens). */
  @GetMapping("/documents/current")
  @PreAuthorize("permitAll()")
  public List<DocumentView> current() {
    return policies.current();
  }

  @GetMapping("/consents")
  @PreAuthorize("isAuthenticated()")
  public ConsentStatus consents(@AuthenticationPrincipal Jwt jwt) {
    return policies.status(accounts.require(Principals.publicId(jwt)).id());
  }

  @PostMapping("/acceptances")
  @PreAuthorize("isAuthenticated()")
  public ConsentStatus accept(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AcceptRequest body) {
    long userId = accounts.require(Principals.publicId(jwt)).id();
    acceptances.accept(userId, body.documentIds(), AcceptanceService.SETTINGS);
    return policies.status(userId);
  }

  /**
   * Pre-check for account deletion: open orders and claims block it; points and coupons are lost.
   */
  @GetMapping("/deletion/blockers")
  @PreAuthorize("isAuthenticated()")
  public DeletionBlockersView blockers(@AuthenticationPrincipal Jwt jwt) {
    return deletion.blockers(accounts.require(Principals.publicId(jwt)).id());
  }

  /** Needs a fresh step-up token (X-Step-Up-Token): deleting an account is irreversible. */
  @PostMapping("/deletion")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @PreAuthorize("isAuthenticated()")
  public DeletionView delete(
      @AuthenticationPrincipal Jwt jwt,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @Valid @RequestBody DeletionRequest body) {
    long userId = accounts.require(Principals.publicId(jwt)).id();
    deletion.assertDeletable(userId);
    if (!stepUp.consume(new Actor(userId, Set.of()), stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED, ProblemException.STEP_UP_REQUIRED, "step-up required");
    }
    return deletion.request(userId);
  }

  @PostMapping("/exports")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @PreAuthorize("isAuthenticated()")
  public ExportView requestExport(@AuthenticationPrincipal Jwt jwt) {
    return exports.request(Principals.publicId(jwt));
  }

  @GetMapping("/exports/{id}")
  @PreAuthorize("isAuthenticated()")
  public ExportView export(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
    return exports.get(Principals.publicId(jwt), id);
  }

  /**
   * Signed link from {@link #export}. No bearer token: the HMAC and expiry are the authorization.
   */
  @GetMapping("/exports/{id}/download")
  @PreAuthorize("permitAll()")
  public ResponseEntity<byte[]> download(
      @PathVariable UUID id, @RequestParam("exp") long exp, @RequestParam("sig") String sig) {
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_JSON)
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"personal-data.json\"")
        .header(HttpHeaders.CACHE_CONTROL, "no-store")
        .body(exports.download(id, exp, sig));
  }
}
