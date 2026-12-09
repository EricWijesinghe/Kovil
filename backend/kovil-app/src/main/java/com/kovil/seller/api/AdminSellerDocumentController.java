package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.KycDocumentLink;
import com.kovil.seller.internal.KycDocumentService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * KYC document links for staff review. DEVELOPER and ADMIN always; STAFF only with the seller KYC
 * read permission. Every other role gets 403 before the service runs.
 */
@RestController
@RequestMapping("/v1/admin")
public class AdminSellerDocumentController {

  static final String KYC_DOCUMENT_ROLES =
      "hasRole('DEVELOPER') or hasRole('ADMIN')"
          + " or (hasRole('STAFF') and hasAuthority('"
          + SellerPermissions.KYC_READ
          + "'))";

  private final KycDocumentService service;

  public AdminSellerDocumentController(KycDocumentService service) {
    this.service = service;
  }

  @GetMapping("/sellers/{id}/kyc-documents/{docType}")
  @PreAuthorize(KYC_DOCUMENT_ROLES)
  public ResponseEntity<KycDocumentLink> sellerDocument(
      @PathVariable UUID id,
      @PathVariable String docType,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      Authentication authentication) {
    KycDocumentLink link =
        service.viewForSeller(Actor.from(authentication), id, docType, stepUpToken);
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(link);
  }

  @GetMapping("/seller-applications/{id}/kyc-documents/{docType}")
  @PreAuthorize(KYC_DOCUMENT_ROLES)
  public ResponseEntity<KycDocumentLink> applicationDocument(
      @PathVariable UUID id,
      @PathVariable String docType,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      Authentication authentication) {
    KycDocumentLink link =
        service.viewForApplication(Actor.from(authentication), id, docType, stepUpToken);
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(link);
  }
}
