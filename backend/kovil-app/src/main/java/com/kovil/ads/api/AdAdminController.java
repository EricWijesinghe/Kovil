package com.kovil.ads.api;

import com.kovil.ads.AdEventService;
import com.kovil.ads.AdminAdQueryService;
import com.kovil.ads.AdminAdService;
import com.kovil.ads.api.AdsDtos.CampaignPatch;
import com.kovil.ads.api.AdsDtos.CampaignRequest;
import com.kovil.ads.api.AdsDtos.CampaignView;
import com.kovil.ads.api.AdsDtos.ConversionRequest;
import com.kovil.ads.api.AdsDtos.CreativeRequest;
import com.kovil.ads.api.AdsDtos.CreativeView;
import com.kovil.ads.api.AdsDtos.FlightRequest;
import com.kovil.ads.api.AdsDtos.IdResponse;
import com.kovil.ads.api.AdsDtos.ReviewRequest;
import com.kovil.ads.api.AdsDtos.StatusRequest;
import com.kovil.ads.api.AdsDtos.VariantResult;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.time.Instant;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Staff endpoints for campaigns, flights, creatives, review and conversion postbacks. */
@RestController
@RequestMapping("/v1/admin/ads")
class AdAdminController {

  private static final String MANAGE = "hasAuthority('ad:manage')";
  private static final String REVIEW = "hasAuthority('ad:review')";

  private static final String READ = "hasAnyAuthority('ad:manage','ad:review')";

  private final AdminAdService admin;
  private final AdminAdQueryService queries;
  private final AdEventService events;

  AdAdminController(AdminAdService admin, AdminAdQueryService queries, AdEventService events) {
    this.admin = admin;
    this.queries = queries;
    this.events = events;
  }

  @GetMapping("/campaigns")
  @PreAuthorize(READ)
  CursorPage<CampaignView> listCampaigns(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String placement,
      @RequestParam(required = false) String partner,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return queries.campaigns(status, placement, partner, cursor, Limit.clamp(limit));
  }

  @PatchMapping("/campaigns/{id}")
  @PreAuthorize(MANAGE)
  CampaignView patchCampaign(@PathVariable UUID id, @RequestBody CampaignPatch body) {
    return admin.updateCampaign(id, body);
  }

  @GetMapping("/campaigns/{id}/creatives")
  @PreAuthorize(READ)
  List<CreativeView> creatives(@PathVariable UUID id) {
    return queries.creatives(id);
  }

  @GetMapping("/campaigns/{id}/ab-results")
  @PreAuthorize(READ)
  List<VariantResult> abResults(@PathVariable UUID id) {
    return queries.variantResults(id);
  }

  @PostMapping("/campaigns")
  @PreAuthorize(MANAGE)
  ResponseEntity<IdResponse> createCampaign(@RequestBody CampaignRequest body) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new IdResponse(admin.createCampaign(body)));
  }

  @PutMapping("/campaigns/{id}/status")
  @PreAuthorize(MANAGE)
  ResponseEntity<Void> setStatus(@PathVariable UUID id, @RequestBody StatusRequest body) {
    admin.setStatus(id, body.status());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/campaigns/{id}/flights")
  @PreAuthorize(MANAGE)
  ResponseEntity<IdResponse> addFlight(@PathVariable UUID id, @RequestBody FlightRequest body) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new IdResponse(admin.addFlight(id, body)));
  }

  @PostMapping("/campaigns/{id}/creatives")
  @PreAuthorize(MANAGE)
  ResponseEntity<IdResponse> createCreative(
      Authentication authentication, @PathVariable UUID id, @RequestBody CreativeRequest body) {
    long actorId = Actor.from(authentication).userId();
    UUID creativeId = admin.createCreative(id, body, actorId);
    return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(creativeId));
  }

  @PostMapping("/creatives/{id}/review")
  @PreAuthorize(REVIEW)
  ResponseEntity<Void> review(@PathVariable UUID id, @RequestBody ReviewRequest body) {
    admin.decideCreative(id, body.approve());
    return ResponseEntity.noContent().build();
  }

  /** Partner conversion postback, server to server. Idempotent on conversionRef. */
  @PostMapping("/conversions")
  @PreAuthorize(MANAGE)
  ResponseEntity<Void> conversion(@RequestBody ConversionRequest body) {
    if (body.conversionRef() == null || body.conversionRef().isBlank() || body.amountKrw() < 0) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "invalid conversion");
    }
    events.attributeConversion(
        body.serveId(), body.conversionRef(), body.amountKrw(), Instant.now());
    return ResponseEntity.accepted().build();
  }
}
