package com.kovil.returns.api;

import com.kovil.returns.api.ReturnDtos.CreateReturnRequest;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.internal.ReturnQuoteService;
import com.kovil.returns.internal.ReturnService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Buyer side of returns and exchanges. Every lookup is scoped to the caller's own orders. */
@RestController
public class ReturnsController {

  private final ReturnService service;
  private final ReturnQuoteService quotes;

  public ReturnsController(ReturnService service, ReturnQuoteService quotes) {
    this.service = service;
    this.quotes = quotes;
  }

  @PostMapping("/v1/orders/{orderId}/returns")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + ReturnPermissions.REQUEST + "')")
  public ReturnView request(
      Authentication authentication,
      @PathVariable("orderId") UUID orderId,
      @Valid @RequestBody CreateReturnRequest request) {
    return service.request(Actor.from(authentication).userId(), orderId, request);
  }

  @GetMapping("/v1/orders/{orderId}/returns")
  @PreAuthorize("hasAuthority('" + ReturnPermissions.READ + "')")
  public List<ReturnView> listForOrder(
      Authentication authentication, @PathVariable("orderId") UUID orderId) {
    return service.listForOrder(Actor.from(authentication).userId(), orderId);
  }

  @GetMapping("/v1/orders/{orderId}/returns/quote")
  @PreAuthorize("hasAuthority('" + ReturnPermissions.READ + "')")
  public ReturnQuoteView quote(
      Authentication authentication,
      @PathVariable("orderId") UUID orderId,
      @RequestParam("lines") String lines,
      @RequestParam(value = "reason", required = false) ReturnReason reason) {
    return quotes.quote(
        Actor.from(authentication).userId(), orderId, ReturnQuoteService.parseLines(lines), reason);
  }

  @PostMapping("/v1/returns/{id}/help")
  @PreAuthorize("hasAuthority('" + ReturnPermissions.REQUEST + "')")
  public ReturnView requestHelp(Authentication authentication, @PathVariable("id") UUID id) {
    return service.requestHelp(Actor.from(authentication).userId(), id);
  }

  @GetMapping("/v1/returns/{id}")
  @PreAuthorize("hasAuthority('" + ReturnPermissions.READ + "')")
  public ReturnView get(Authentication authentication, @PathVariable("id") UUID id) {
    return service.get(Actor.from(authentication).userId(), id);
  }
}
