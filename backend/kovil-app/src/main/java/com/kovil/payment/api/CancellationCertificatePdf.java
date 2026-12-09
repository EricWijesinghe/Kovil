package com.kovil.payment.api;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * One-page PDF with Helvetica text lines, for the buyer's cancellation certificate. Hand-written so
 * no PDF library is needed. Text is ASCII only: other characters print as '?'.
 */
final class CancellationCertificatePdf {

  private static final String PAGE =
      "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842]"
          + " /Resources << /Font << /F1 5 0 R >> >> /Contents 4 0 R >>";
  private static final char BACKSLASH = (char) 92;
  private static final int LINE_HEIGHT = 16;
  private static final int TOP = 760;
  private static final DateTimeFormatter STAMP =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'", Locale.ROOT)
          .withZone(java.time.ZoneOffset.UTC);

  private CancellationCertificatePdf() {}

  static List<String> lines(CancellationCertificate cert) {
    return List.of(
        "Kovil - Order cancellation certificate",
        "",
        "Order ID: " + cert.orderId(),
        String.format(Locale.ROOT, "Refunded amount: KRW %,d", cert.refundedKrw()),
        "Refunded at: " + STAMP.format(cert.refundedAt()),
        "Cancel approval no.: "
            + (cert.approvalNo() == null
                ? "not yet reported by the card company"
                : cert.approvalNo()),
        "",
        "Keep this certificate and show it to your bank or card company when a refund is missing.");
  }

  static byte[] render(List<String> lines) {
    String content = contentStream(lines);
    List<String> objects = new ArrayList<>();
    objects.add("<< /Type /Catalog /Pages 2 0 R >>");
    objects.add("<< /Type /Pages /Kids [3 0 R] /Count 1 >>");
    objects.add(PAGE);
    objects.add("<< /Length " + content.length() + " >>\nstream\n" + content + "\nendstream");
    objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>");
    return assemble(objects);
  }

  private static String contentStream(List<String> lines) {
    StringBuilder out =
        new StringBuilder("BT /F1 12 Tf 60 " + TOP + " Td " + LINE_HEIGHT + " TL\n");
    for (String line : lines) {
      out.append('(').append(escape(line)).append(") '\n");
    }
    return out.append("ET").toString();
  }

  /** Writes the header, numbered objects and the cross-reference table with exact byte offsets. */
  private static byte[] assemble(List<String> objects) {
    StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
    List<Integer> offsets = new ArrayList<>();
    for (int i = 0; i < objects.size(); i++) {
      offsets.add(pdf.length());
      pdf.append(i + 1).append(" 0 obj\n").append(objects.get(i)).append("\nendobj\n");
    }
    int xref = pdf.length();
    pdf.append("xref\n0 ").append(objects.size() + 1).append("\n0000000000 65535 f \n");
    for (int offset : offsets) {
      pdf.append(String.format("%010d 00000 n \n", offset));
    }
    pdf.append("trailer\n<< /Size ")
        .append(objects.size() + 1)
        .append(" /Root 1 0 R >>\nstartxref\n")
        .append(xref)
        .append("\n%%EOF\n");
    return pdf.toString().getBytes(StandardCharsets.US_ASCII);
  }

  private static String escape(String text) {
    StringBuilder out = new StringBuilder();
    for (char c : text.toCharArray()) {
      if (c == '(' || c == ')' || c == BACKSLASH) {
        out.append(BACKSLASH).append(c);
      } else if (c < 32 || c > 126) {
        out.append('?');
      } else {
        out.append(c);
      }
    }
    return out.toString();
  }
}
