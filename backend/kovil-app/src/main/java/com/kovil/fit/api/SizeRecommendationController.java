package com.kovil.fit.api;

import com.kovil.fit.api.FitDtos.SizeRecommendationView;
import com.kovil.fit.internal.SizeRecommendationService;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Personal size pick for a live product, from its size chart and similar buyers' fit votes. */
@RestController
@RequestMapping("/v1/products/{productId}/size-recommendation")
public class SizeRecommendationController {

  private static final String MANAGE_AUTHORITY = "hasAuthority('" + FitPermissions.MANAGE + "')";

  private final SizeRecommendationService service;

  public SizeRecommendationController(SizeRecommendationService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(MANAGE_AUTHORITY)
  public SizeRecommendationView recommend(
      Authentication authentication, @PathVariable("productId") UUID productId) {
    return service.recommend(Actor.from(authentication).userId(), productId);
  }
}
