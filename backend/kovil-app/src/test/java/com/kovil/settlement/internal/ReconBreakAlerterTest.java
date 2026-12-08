package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ReconBreakAlerterTest {

  private static final String URL = "https://hooks.example.test/services/T000/B000/secret";
  private static final String MESSAGE = "recon break 2026-12-06 kind=PG_TOTAL_MISMATCH";

  @Test
  void postsSlackStyleTextToWebhook() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server
        .expect(requestTo(URL))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().string(Matchers.containsString("\"text\":\"" + MESSAGE + "\"")))
        .andRespond(withSuccess("ok", null));

    new ReconBreakAlerter(builder, URL).alert(MESSAGE);

    server.verify();
  }

  @Test
  void deliveryFailureIsLoggedNotThrown() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server.expect(requestTo(URL)).andRespond(withServerError());
    ReconBreakAlerter alerter = new ReconBreakAlerter(builder, URL);

    assertThatCode(() -> alerter.alert(MESSAGE)).doesNotThrowAnyException();
    server.verify();
  }

  @Test
  void blankWebhookMakesNoHttpCall() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    new ReconBreakAlerter(builder, "").alert(MESSAGE);

    server.verify();
  }

  @Test
  void plainHttpWebhookIsRejectedAtStartup() {
    RestClient.Builder builder = RestClient.builder();

    assertThatThrownBy(() -> new ReconBreakAlerter(builder, "http://hooks.example.test/x"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("https");
  }
}
