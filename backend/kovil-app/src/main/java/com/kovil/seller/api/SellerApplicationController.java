package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import com.kovil.seller.api.SellerDtos.ApplicationView;
import com.kovil.seller.api.SellerDtos.DocumentRequest;
import com.kovil.seller.api.SellerDtos.DocumentView;
import com.kovil.seller.internal.SellerDocumentService;
import com.kovil.seller.internal.SellerService;
import com.kovil.shared.security.Actor;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Customer side of the SELLER grant. The grant itself is applied by rbac on SellerApproved. */
@RestController
@RequestMapping("/v1/seller-applications")
public class SellerApplicationController {

  private final SellerService service;
  private final SellerDocumentService documents;

  public SellerApplicationController(SellerService service, SellerDocumentService documents) {
    this.service = service;
    this.documents = documents;
  }

  @PostMapping
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<ApplicationView> apply(
      Authentication authentication, @RequestBody ApplicationDraft draft) {
    ApplicationView view = service.apply(Actor.from(authentication).userId(), draft);
    return ResponseEntity.status(HttpStatus.CREATED).body(view);
  }

  /** Attaches an uploaded document to the caller's open application. Replaces the same type. */
  @PostMapping("/me/documents")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("isAuthenticated()")
  public void attachDocument(Authentication authentication, @RequestBody DocumentRequest body) {
    documents.attach(Actor.from(authentication).userId(), body.docType(), body.mediaId());
  }

  @GetMapping("/me")
  @PreAuthorize("isAuthenticated()")
  public ApplicationView mine(Authentication authentication) {
    return service.myApplication(Actor.from(authentication).userId());
  }

  /** The caller's onboarding documents, each with the reviewer's rejection reason when refused. */
  @GetMapping("/me/documents")
  @PreAuthorize("isAuthenticated()")
  public List<DocumentView> myDocuments(Authentication authentication) {
    return documents.mine(Actor.from(authentication).userId());
  }
}
