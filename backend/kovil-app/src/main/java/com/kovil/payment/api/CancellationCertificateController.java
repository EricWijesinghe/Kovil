package com.kovil.payment.api;

import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Buyer cancellation certificate (PDF) for the refund of their own order. Foreign ids are 404. */
@RestController
@RequestMapping("/v1/orders/{orderId}/cancel-certificate")
public class CancellationCertificateController {

  private final PaymentApi payments;

  public CancellationCertificateController(PaymentApi payments) {
    this.payments = payments;
  }

  @GetMapping(produces = MediaType.APPLICATION_PDF_VALUE)
  @PreAuthorize("hasAuthority('" + PaymentPermissions.RECEIPT_READ + "')")
  public ResponseEntity<byte[]> pdf(
      Authentication authentication, @PathVariable("orderId") UUID orderId) {
    CancellationCertificate cert =
        payments
            .cancellationCertificate(Actor.from(authentication).userId(), orderId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found"));
    byte[] body = CancellationCertificatePdf.render(CancellationCertificatePdf.lines(cert));
    return ResponseEntity.ok()
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment()
                .filename("cancel-" + orderId + ".pdf")
                .build()
                .toString())
        .contentType(MediaType.APPLICATION_PDF)
        .body(body);
  }
}
