package com.kovil.ads.api;

import com.kovil.ads.SellerAdService;
import com.kovil.ads.api.AdsDtos.CampaignView;
import com.kovil.ads.api.AdsDtos.CreativeRequest;
import com.kovil.ads.api.AdsDtos.CreativeView;
import com.kovil.ads.api.AdsDtos.IdResponse;
import com.kovil.ads.api.AdsDtos.SellerCampaignPatch;
import com.kovil.ads.api.AdsDtos.SellerCampaignRequest;
import com.kovil.ads.api.AdsDtos.VariantResult;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller self-serve ad campaigns. Scoped to the caller's own campaigns (foreign ids are 404). */
@RestController
@RequestMapping("/v1/seller/ads")
class SellerAdController {

  private static final String READ = "hasAuthority('ads:seller:read')";
  private static final String MANAGE = "hasAuthority('ads:seller:manage')";

  private final SellerAdService service;

  SellerAdController(SellerAdService service) {
    this.service = service;
  }

  @GetMapping("/campaigns")
  @PreAuthorize(READ)
  List<CampaignView> list(Authentication authentication) {
    return service.list(Actor.from(authentication).userId());
  }

  @PostMapping("/campaigns")
  @PreAuthorize(MANAGE)
  ResponseEntity<IdResponse> create(
      Authentication authentication, @RequestBody SellerCampaignRequest body) {
    UUID id = service.create(Actor.from(authentication).userId(), body);
    return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
  }

  @PatchMapping("/campaigns/{id}")
  @PreAuthorize(MANAGE)
  CampaignView patch(
      Authentication authentication, @PathVariable UUID id, @RequestBody SellerCampaignPatch body) {
    return service.update(Actor.from(authentication).userId(), id, body);
  }

  @GetMapping("/campaigns/{id}/creatives")
  @PreAuthorize(READ)
  List<CreativeView> creatives(Authentication authentication, @PathVariable UUID id) {
    return service.creatives(Actor.from(authentication).userId(), id);
  }

  /** Submits a BLOCK creative into the staff review queue (review_status REVIEW). */
  @PostMapping("/campaigns/{id}/creatives")
  @PreAuthorize(MANAGE)
  ResponseEntity<IdResponse> createCreative(
      Authentication authentication, @PathVariable UUID id, @RequestBody CreativeRequest body) {
    UUID creativeId = service.createCreative(Actor.from(authentication).userId(), id, body);
    return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(creativeId));
  }

  /** Per-variant impressions, clicks, conversions and spend for one owned campaign. */
  @GetMapping("/campaigns/{id}/stats")
  @PreAuthorize(READ)
  List<VariantResult> stats(Authentication authentication, @PathVariable UUID id) {
    return service.stats(Actor.from(authentication).userId(), id);
  }
}
