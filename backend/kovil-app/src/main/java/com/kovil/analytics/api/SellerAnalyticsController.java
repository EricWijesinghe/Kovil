package com.kovil.analytics.api;

import static com.kovil.analytics.api.AnalyticsPermissions.SELLER_READ;

import com.kovil.analytics.api.AnalyticsDtos.SellerKpis;
import com.kovil.analytics.internal.AnalyticsService;
import com.kovil.shared.security.Actor;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Seller KPIs. Scoped to the caller's own seller id; the caller never passes one. */
@RestController
@RequestMapping("/v1/seller/analytics")
public class SellerAnalyticsController {

  private static final String READ = "hasAuthority('" + SELLER_READ + "')";

  private final AnalyticsService analytics;

  public SellerAnalyticsController(AnalyticsService analytics) {
    this.analytics = analytics;
  }

  @GetMapping("/kpis")
  @PreAuthorize(READ)
  public SellerKpis kpis(
      Authentication authentication,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return analytics.sellerKpis(Actor.from(authentication).userId(), from, to);
  }
}
