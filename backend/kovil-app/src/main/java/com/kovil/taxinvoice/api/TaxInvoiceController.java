package com.kovil.taxinvoice.api;

import com.kovil.taxinvoice.api.TaxInvoiceDtos.B2bRequest;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.CashReceiptRequest;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.CashReceiptView;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.InvoiceView;
import com.kovil.taxinvoice.internal.TaxInvoiceService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Buyer requests for a B2B tax invoice or a cash receipt on one of their paid orders. */
@RestController
@RequestMapping("/v1/tax-invoices")
public class TaxInvoiceController {

  private final TaxInvoiceService service;

  public TaxInvoiceController(TaxInvoiceService service) {
    this.service = service;
  }

  @PostMapping("/b2b")
  @PreAuthorize("isAuthenticated()")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public InvoiceView requestB2b(@AuthenticationPrincipal Jwt jwt, @RequestBody B2bRequest request) {
    return service.requestB2b(jwt, request);
  }

  @PostMapping("/cash-receipts")
  @PreAuthorize("isAuthenticated()")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public CashReceiptView requestCashReceipt(
      @AuthenticationPrincipal Jwt jwt, @RequestBody CashReceiptRequest request) {
    return service.requestCashReceipt(jwt, request);
  }
}
