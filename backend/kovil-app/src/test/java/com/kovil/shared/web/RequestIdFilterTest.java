package com.kovil.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

  @Test
  void keepsSafeClientRequestIdAndEchoesHeader() throws Exception {
    var request = new MockHttpServletRequest();
    request.addHeader("X-Request-Id", "abc-123.v1");
    var response = new MockHttpServletResponse();

    new RequestIdFilter().doFilter(request, response, new MockFilterChain());

    assertThat(response.getHeader("X-Request-Id")).isEqualTo("abc-123.v1");
    assertThat(MDC.get("requestId")).isNull();
  }

  @Test
  void replacesUnsafeClientRequestIdWithGeneratedUuid() {
    String id = RequestIdFilter.requestIdFrom("a\r\nInjected: 1");

    assertThat(id).doesNotContain("\r", "\n").hasSize(36);
  }

  @Test
  void generatesIdWhenHeaderMissingAndExposesMdcInsideChain() throws Exception {
    var response = new MockHttpServletResponse();
    String[] seen = new String[1];
    FilterChain chain = (req, res) -> seen[0] = MDC.get("requestId");

    new RequestIdFilter().doFilter(new MockHttpServletRequest(), response, chain);

    assertThat(seen[0]).isNotBlank().isEqualTo(response.getHeader("X-Request-Id"));
  }
}
