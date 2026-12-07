package com.kovil.sellerassist.api;

import com.kovil.sellerassist.api.SellerAssistDtos.ListingDraft;
import com.kovil.sellerassist.api.SellerAssistDtos.ListingDraftRequest;
import com.kovil.sellerassist.internal.ListingDraftService;
import com.kovil.shared.security.Actor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Drafts listing copy for the seller wizard. Nothing is persisted or submitted here. */
@RestController
@RequestMapping("/v1/seller/assist")
public class SellerAssistController {

  private final ListingDraftService service;

  public SellerAssistController(ListingDraftService service) {
    this.service = service;
  }

  @PostMapping("/listing-drafts")
  @PreAuthorize("hasAuthority('" + SellerAssistPermissions.USE + "')")
  public ListingDraft draft(Authentication authentication, @RequestBody ListingDraftRequest body) {
    return service.draft(Actor.from(authentication), body);
  }
}
