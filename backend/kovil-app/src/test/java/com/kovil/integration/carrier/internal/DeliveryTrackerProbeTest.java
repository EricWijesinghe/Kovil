package com.kovil.integration.carrier.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.system.api.IntegrationProbe.ProbeResult;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class DeliveryTrackerProbeTest {

  private static final String BASE = "https://tracker.test/graphql";

  private final RestClient.Builder builder = RestClient.builder();
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

  private DeliveryTrackerProbe probe(FakeIntegrationCredentials credentials) {
    var properties = new DeliveryTrackerProperties(BASE, "", "", null);
    return new DeliveryTrackerProbe(
        builder, new DeliveryTrackerKeys(properties, credentials), properties, JsonMapper.shared());
  }

  private static FakeIntegrationCredentials keys() {
    return new FakeIntegrationCredentials()
        .text(DeliveryTrackerKeys.CLIENT_ID, "cid")
        .secret(DeliveryTrackerKeys.CLIENT_SECRET, "sec");
  }

  @Test
  void unsetKeysAreNotConfiguredWithoutCallingVendor() {
    var probe = probe(new FakeIntegrationCredentials());

    assertThat(probe.vendor()).isEqualTo("delivery_tracker");
    assertThat(probe.configured()).isFalse();
    assertThat(probe.probe()).isEqualTo(ProbeResult.notConfigured());
    server.verify();
  }

  @Test
  void dataResponseWithKeyHeaderPasses() {
    server
        .expect(requestTo(BASE))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header("Authorization", "TRACKQL-API-KEY cid:sec"))
        .andRespond(
            withSuccess("{\"data\":{\"carriers\":{\"edges\":[]}}}", MediaType.APPLICATION_JSON));

    assertThat(probe(keys()).probe()).isEqualTo(ProbeResult.passed());
    server.verify();
  }

  @Test
  void unauthenticatedGraphqlErrorIsRejected() {
    server
        .expect(requestTo(BASE))
        .andRespond(
            withSuccess(
                "{\"errors\":[{\"message\":\"no\",\"extensions\":{\"code\":\"UNAUTHENTICATED\"}}]}",
                MediaType.APPLICATION_JSON));

    assertThat(probe(keys()).probe()).isEqualTo(ProbeResult.rejected());
  }

  @Test
  void http401IsRejectedAndServerErrorIsUnreachable() {
    server.expect(requestTo(BASE)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
    assertThat(probe(keys()).probe()).isEqualTo(ProbeResult.rejected());

    server.reset();
    server.expect(requestTo(BASE)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));
    assertThat(probe(keys()).probe()).isEqualTo(ProbeResult.unreachable());
  }
}
