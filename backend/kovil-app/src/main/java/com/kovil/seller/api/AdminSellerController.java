package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.AdminApplicationView;
import com.kovil.seller.api.SellerDtos.AdminSellerItem;
import com.kovil.seller.api.SellerDtos.AdminSellerKyc;
import com.kovil.seller.api.SellerDtos.ApplicationView;
import com.kovil.seller.api.SellerDtos.ExposureBlockRequest;
import com.kovil.seller.api.SellerDtos.RejectRequest;
import com.kovil.seller.internal.SellerService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import com.kovil.trust.api.TrustPermissions;
import com.kovil.user.api.PiiRevealService;
import com.kovil.user.api.UserDtos.ContactReveal;
import com.kovil.user.api.UserDtos.PiiRevealRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff seller review: queue (with KYC summary), approve and reject (grants SELLER via
 * SellerApproved), seller list, seller KYC detail.
 */
@RestController
@RequestMapping("/v1/admin")
public class AdminSellerController {

  /**
   * JWT authorities carry ROLE_* only (SecurityConfig.authorities), so staff reads gate on roles.
   */
  private static final String STAFF_PLUS = "hasAnyRole('DEVELOPER','ADMIN','STAFF')";

  private final SellerService service;
  private final PiiRevealService piiReveal;

  public AdminSellerController(SellerService service, PiiRevealService piiReveal) {
    this.service = service;
    this.piiReveal = piiReveal;
  }

  /** Exposure limit for a seller (penalty ledger, 14 days). Audited; needs sanction write. */
  @PostMapping("/sellers/{id}/exposure-block")
  @PreAuthorize("hasAuthority('" + TrustPermissions.SANCTION_WRITE + "')")
  public void exposureBlock(
      @PathVariable UUID id,
      Authentication authentication,
      @Valid @RequestBody ExposureBlockRequest body) {
    service.blockExposure(id, Actor.from(authentication), body.reason());
  }

  /** Seller contact reveal: same step-up, reason and audit as the user PII reveal. */
  @PostMapping("/sellers/{id}/pii-reveal")
  @PreAuthorize("hasAuthority('" + Permissions.PII_REVEAL + "')")
  public ContactReveal revealContacts(
      @PathVariable UUID id,
      Authentication authentication,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @Valid @RequestBody PiiRevealRequest body) {
    UUID userPublicId = service.userPublicIdOf(id);
    return piiReveal.reveal(Actor.from(authentication), userPublicId, body.reason(), stepUpToken);
  }

  @GetMapping("/sellers")
  @PreAuthorize("hasAuthority('" + SellerPermissions.KYC_READ + "')")
  public CursorPage<AdminSellerItem> sellers(
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.sellers(cursor, Limit.clamp(limit));
  }

  @GetMapping("/sellers/{id}/kyc")
  @PreAuthorize(STAFF_PLUS)
  public AdminSellerKyc sellerKyc(@PathVariable UUID id) {
    return service.sellerKyc(id);
  }

  @GetMapping("/seller-applications")
  @PreAuthorize(STAFF_PLUS)
  public CursorPage<AdminApplicationView> applications(
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.openApplications(cursor, Limit.clamp(limit));
  }

  @PostMapping("/seller-applications/{id}/approve")
  @PreAuthorize("hasAuthority('" + SellerPermissions.KYC_REVIEW + "')")
  public ApplicationView approve(@PathVariable UUID id, Authentication authentication) {
    return service.approve(id, Actor.from(authentication).userId());
  }

  @PostMapping("/seller-applications/{id}/reject")
  @PreAuthorize("hasAuthority('" + SellerPermissions.KYC_REVIEW + "')")
  public ApplicationView reject(
      @PathVariable UUID id, @RequestBody RejectRequest body, Authentication authentication) {
    String reason = body == null ? null : body.reason();
    return service.reject(id, Actor.from(authentication).userId(), reason);
  }
}
