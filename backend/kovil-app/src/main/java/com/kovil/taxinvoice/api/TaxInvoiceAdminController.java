package com.kovil.taxinvoice.api;

import static com.kovil.taxinvoice.api.TaxInvoicePermissions.READ;
import static com.kovil.taxinvoice.api.TaxInvoicePermissions.RETRY;
import static com.kovil.taxinvoice.api.TaxInvoicePermissions.STATEMENT_ISSUE;

import com.kovil.taxinvoice.api.TaxInvoiceDtos.CashReceiptView;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.InvoiceView;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.StatementRequest;
import com.kovil.taxinvoice.api.TaxInvoiceDtos.StatementResult;
import com.kovil.taxinvoice.internal.CommissionStatementService;
import com.kovil.taxinvoice.internal.TaxInvoiceService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff console: list issuance records, re-queue failures, generate commission statements. */
@RestController
@RequestMapping("/v1/admin/tax-invoices")
public class TaxInvoiceAdminController {

  private final TaxInvoiceService service;
  private final CommissionStatementService statements;

  public TaxInvoiceAdminController(
      TaxInvoiceService service, CommissionStatementService statements) {
    this.service = service;
    this.statements = statements;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + READ + "')")
  public List<InvoiceView> list(@RequestParam(name = "status", required = false) String status) {
    return service.listInvoices(status);
  }

  @GetMapping("/cash-receipts")
  @PreAuthorize("hasAuthority('" + READ + "')")
  public List<CashReceiptView> listCashReceipts(
      @RequestParam(name = "status", required = false) String status) {
    return service.listCashReceipts(status);
  }

  @PostMapping("/{id}/retry")
  @PreAuthorize("hasAuthority('" + RETRY + "')")
  public InvoiceView retry(@PathVariable UUID id) {
    return service.retryInvoice(id);
  }

  @PostMapping("/cash-receipts/{id}/retry")
  @PreAuthorize("hasAuthority('" + RETRY + "')")
  public CashReceiptView retryCashReceipt(@PathVariable UUID id) {
    return service.retryCashReceipt(id);
  }

  @PostMapping("/commission-statements")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @PreAuthorize("hasAuthority('" + STATEMENT_ISSUE + "')")
  public StatementResult generateStatements(@RequestBody StatementRequest request) {
    return statements.generate(request.month());
  }
}
