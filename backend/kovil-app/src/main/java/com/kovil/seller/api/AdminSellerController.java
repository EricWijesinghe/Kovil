package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.AdminApplicationView;
import com.kovil.seller.api.SellerDtos.AdminSellerItem;
import com.kovil.seller.api.SellerDtos.AdminSellerKyc;
import com.kovil.seller.api.SellerDtos.ApplicationView;
import com.kovil.seller.api.SellerDtos.RejectRequest;
import com.kovil.seller.api.SellerDtos.SellerCounts;
import com.kovil.seller.api.SellerDtos.SellerQualityMetrics;
import com.kovil.seller.internal.SellerDocumentReviewService;
import com.kovil.seller.internal.SellerService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff seller review: queue (with KYC summary), approve and reject (grants SELLER via
 * SellerApproved), per-document rejection, seller list, seller KYC detail.
 */
@RestController
@RequestMapping("/v1/admin")
public class AdminSellerController {

  /**
   * JWT authorities carry ROLE_* only (SecurityConfig.authorities), so staff reads gate on roles.
   */
  private static final String STAFF_PLUS = "hasAnyRole('DEVELOPER','ADMIN','STAFF')";

  private final SellerService service;
  private final SellerDocumentReviewService documentReview;

  public AdminSellerController(SellerService service, SellerDocumentReviewService documentReview) {
    this.service = service;
    this.documentReview = documentReview;
  }

  @GetMapping("/sellers")
  @PreAuthorize("hasAuthority('" + SellerPermissions.KYC_READ + "')")
  public CursorPage<AdminSellerItem> sellers(
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit,
      @RequestParam(required = false) String status) {
    return service.sellers(cursor, Limit.clamp(limit), SellerStatusParam.parse(status));
  }

  @GetMapping("/sellers/counts")
  @PreAuthorize("hasAuthority('" + SellerPermissions.KYC_READ + "')")
  public SellerCounts counts() {
    return service.counts();
  }

  @GetMapping("/sellers/{id}/kyc")
  @PreAuthorize(STAFF_PLUS)
  public AdminSellerKyc sellerKyc(@PathVariable UUID id) {
    return service.sellerKyc(id);
  }

  @GetMapping("/sellers/{id}/metrics")
  @PreAuthorize(STAFF_PLUS)
  public SellerQualityMetrics sellerMetrics(@PathVariable UUID id) {
    return service.qualityMetrics(id);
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

  /**
   * Rejects one uploaded document with a reason shown to the applicant next to that slot (A-02). An
   * open application moves to REJECTED; the applicant re-uploads and reapplies (S-02).
   */
  @PostMapping("/seller-applications/{id}/documents/{docType}/reject")
  @PreAuthorize("hasAuthority('" + SellerPermissions.KYC_REVIEW + "')")
  public AdminApplicationView rejectDocument(
      @PathVariable UUID id,
      @PathVariable String docType,
      @RequestBody RejectRequest body,
      Authentication authentication) {
    String reason = body == null ? null : body.reason();
    return documentReview.reject(Actor.from(authentication), id, docType, reason);
  }
}
