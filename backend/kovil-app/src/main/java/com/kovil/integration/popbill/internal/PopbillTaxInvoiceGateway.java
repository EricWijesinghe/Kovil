package com.kovil.integration.popbill.internal;

import com.kovil.taxinvoice.api.TaxInvoiceProvider;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Popbill-style tax invoice adapter. Issue endpoint path and field names are UNVERIFIED (the public
 * docs page fetched only described the SDK and auth). Env-gated by
 * kovil.taxinvoice.provider=popbill; refuses every call unless credentials are set.
 */
@Component
@ConditionalOnProperty(name = "kovil.taxinvoice.provider", havingValue = "popbill")
class PopbillTaxInvoiceGateway implements TaxInvoiceProvider {

  private static final String ISSUE_PATH = "/Taxinvoice"; // shortcut: path unverified, check docs
  private static final DateTimeFormatter BASIC_DATE = DateTimeFormatter.BASIC_ISO_DATE;

  private final PopbillProperties properties;
  private final PopbillAuth auth;
  private final RestClient client;

  PopbillTaxInvoiceGateway(
      PopbillProperties properties, PopbillAuth auth, RestClient.Builder builder) {
    this.properties = properties;
    this.auth = auth;
    this.client = builder.baseUrl(properties.baseUrl()).build();
  }

  @Override
  public IssueResult issue(Command c) {
    if (!properties.configured()) {
      throw new IllegalStateException("popbill credentials are not configured");
    }
    Map<?, ?> response =
        client
            .post()
            .uri(ISSUE_PATH)
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.bearer())
            .contentType(MediaType.APPLICATION_JSON)
            .body(body(c))
            .retrieve()
            .body(Map.class);
    Object invoiceNum = response == null ? null : response.get("invoiceNum");
    if (invoiceNum == null) {
      throw new IllegalStateException("tax invoice response had no invoiceNum");
    }
    return new IssueResult(String.valueOf(invoiceNum));
  }

  private static Map<String, Object> body(Command c) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("invoicerMgtKey", c.mgtKey());
    body.put("writeDate", c.issueDate().format(BASIC_DATE));
    body.put("issueType", "정발행");
    body.put("taxType", "과세");
    body.put("chargeDirection", "정과금");
    body.put("purposeType", "영수");
    body.put("invoicerCorpNum", c.supplierBrn());
    body.put("invoicerCorpName", c.supplierName());
    body.put("invoicerCEOName", c.supplierCeo());
    body.put("invoiceeType", "사업자");
    body.put("invoiceeCorpNum", c.buyerBrn());
    body.put("invoiceeCorpName", c.buyerName());
    body.put("invoiceeCEOName", c.buyerCeo() == null ? "" : c.buyerCeo());
    body.put("invoiceeEmail1", c.buyerEmail() == null ? "" : c.buyerEmail());
    body.put("supplyCostTotal", String.valueOf(c.supplyKrw()));
    body.put("taxTotal", String.valueOf(c.vatKrw()));
    body.put("totalAmount", String.valueOf(c.supplyKrw() + c.vatKrw()));
    return body;
  }
}
