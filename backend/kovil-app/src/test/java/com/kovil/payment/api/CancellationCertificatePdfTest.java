package com.kovil.payment.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CancellationCertificatePdfTest {

  private static final String BS = String.valueOf((char) 92);

  @Test
  void rendersPdfWhoseCrossReferenceOffsetsPointAtEachObject() {
    String pdf =
        new String(
            CancellationCertificatePdf.render(List.of("Kovil certificate", "Refunded")),
            StandardCharsets.US_ASCII);

    assertThat(pdf).startsWith("%PDF-1.4\n").endsWith("%%EOF\n");
    int xref = Integer.parseInt(pdf.substring(pdf.indexOf("startxref\n") + 10).split("\n")[0]);
    assertThat(pdf.substring(xref, xref + 4)).isEqualTo("xref");
    String[] entries = pdf.substring(xref).split("\n");
    for (int i = 1; i <= 5; i++) {
      int offset = Integer.parseInt(entries[i + 2].substring(0, 10));
      assertThat(pdf.substring(offset)).startsWith(i + " 0 obj\n");
    }
  }

  @Test
  void escapesDelimitersAndReplacesNonAsciiText() {
    String pdf =
        new String(
            CancellationCertificatePdf.render(List.of("a (b) " + BS + " c é")),
            StandardCharsets.US_ASCII);

    assertThat(pdf).contains("(a " + BS + "(b" + BS + ") " + BS + BS + " c ?) '");
  }

  @Test
  void certificateLinesShowAmountAndPendingApprovalPlaceholder() {
    var cert = new CancellationCertificate(UUID.randomUUID(), 12_345L, Instant.EPOCH, null);

    List<String> lines = CancellationCertificateController.lines(cert);

    assertThat(lines).anyMatch(l -> l.equals("Refunded amount: KRW 12,345"));
    assertThat(lines).anyMatch(l -> l.endsWith("not yet reported by the card company"));
  }

  @Test
  void certificateLinesShowApprovalNumberOnceReported() {
    var cert = new CancellationCertificate(UUID.randomUUID(), 500L, Instant.EPOCH, "APV-42");

    assertThat(CancellationCertificateController.lines(cert))
        .anyMatch(l -> l.equals("Cancel approval no.: APV-42"));
  }
}
