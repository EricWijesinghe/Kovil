package com.kovil.auth.internal;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;

/**
 * Writes a fixed RFC 9457 body for filter-level failures. Inputs are constants, so no escaping is
 * needed.
 */
final class ProblemWriter {

  private ProblemWriter() {}

  static void write(HttpServletResponse res, HttpStatus status, String code, String detail)
      throws IOException {
    res.setStatus(status.value());
    res.setContentType("application/problem+json");
    res.getWriter()
        .write(
            "{\"type\":\"about:blank\",\"title\":\""
                + status.getReasonPhrase()
                + "\",\"status\":"
                + status.value()
                + ",\"detail\":\""
                + detail
                + "\",\"code\":\""
                + code
                + "\"}");
  }
}
