package com.kovil.telecom.api;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.security.Actor;
import com.kovil.telecom.api.TelecomDtos.Applicant;
import com.kovil.telecom.api.TelecomDtos.ArcStatus;
import com.kovil.telecom.api.TelecomDtos.ListingView;
import com.kovil.telecom.api.TelecomDtos.OrderRequest;
import com.kovil.telecom.api.TelecomDtos.OrderView;
import com.kovil.telecom.internal.ListingService;
import com.kovil.telecom.internal.OrderService;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Customer telecom compare and order flow. Partner fulfils; KOVIL holds no stock. */
@RestController
@RequestMapping("/v1")
public class TelecomController {

  private static final String USE = "hasAuthority('" + TelecomPermissions.USE + "')";
  private static final RateRule ORDER_RULE =
      new RateRule("telecom.order", 10, Duration.ofMinutes(10));

  private final ListingService listings;
  private final OrderService orders;
  private final RateLimiter limiter;

  public TelecomController(ListingService listings, OrderService orders, RateLimiter limiter) {
    this.listings = listings;
    this.orders = orders;
    this.limiter = limiter;
  }

  /**
   * Active listings from enabled partners. Eligibility is evaluated only when visaType is given.
   */
  @GetMapping("/telecom/listings")
  @PreAuthorize(USE)
  public List<ListingView> listings(
      @RequestParam(required = false) String visaType,
      @RequestParam(required = false) Integer stayDays,
      @RequestParam(required = false) ArcStatus arcStatus) {
    Applicant applicant =
        visaType == null
            ? null
            : new Applicant(
                visaType,
                stayDays == null ? 0 : stayDays,
                arcStatus == null ? ArcStatus.NONE : arcStatus);
    return listings.publicListings(applicant);
  }

  @PostMapping("/telecom/orders")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(USE)
  public OrderView order(Authentication authentication, @Valid @RequestBody OrderRequest body) {
    long userId = Actor.from(authentication).userId();
    limiter.consume("telecom.order:" + userId, ORDER_RULE);
    return orders.place(userId, body.listingId(), body.applicant());
  }

  @GetMapping("/me/telecom/orders")
  @PreAuthorize(USE)
  public List<OrderView> myOrders(Authentication authentication) {
    return orders.listFor(Actor.from(authentication).userId());
  }
}
