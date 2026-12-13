package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ExpoPushGatewayTest {

  private static final String BASE = "https://exp.host";
  private static final String TOKEN = "ExponentPushToken[abc_123]";

  @Test
  void sendReturnsTicketIdWhenExpoAccepts() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server
        .expect(requestTo(BASE + "/--/api/v2/push/send"))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("\"to\":\"" + TOKEN)))
        .andRespond(
            withSuccess(
                "{\"data\":{\"status\":\"ok\",\"id\":\"ticket-1\"}}", MediaType.APPLICATION_JSON));
    ExpoPushGateway gateway = new ExpoPushGateway(builder, BASE, new FakeIntegrationCredentials());

    String id = gateway.send(Outbound.plain(NotifyChannel.PUSH, TOKEN, "t", "b"));

    assertThat(id).isEqualTo("ticket-1");
    server.verify();
  }

  @Test
  void errorTicketBecomesDeliveryException() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server
        .expect(requestTo(BASE + "/--/api/v2/push/send"))
        .andRespond(
            withSuccess(
                "{\"data\":{\"status\":\"error\",\"message\":\"bad token\"}}",
                MediaType.APPLICATION_JSON));
    ExpoPushGateway gateway = new ExpoPushGateway(builder, BASE, new FakeIntegrationCredentials());

    assertThatThrownBy(() -> gateway.send(Outbound.plain(NotifyChannel.PUSH, TOKEN, "t", "b")))
        .isInstanceOf(DeliveryException.class)
        .hasMessageContaining("bad token");
  }

  @Test
  void receiptsParseDeviceNotRegistered() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server
        .expect(requestTo(BASE + "/--/api/v2/push/getReceipts"))
        .andRespond(
            withSuccess(
                """
                {"data":{"t1":{"status":"ok"},
                 "t2":{"status":"error","message":"gone",
                       "details":{"error":"DeviceNotRegistered"}}}}
                """,
                MediaType.APPLICATION_JSON));
    ExpoPushGateway gateway = new ExpoPushGateway(builder, BASE, new FakeIntegrationCredentials());

    Map<String, ExpoPushGateway.Receipt> receipts = gateway.receipts(List.of("t1", "t2"));

    assertThat(receipts.get("t1").deviceNotRegistered()).isFalse();
    assertThat(receipts.get("t2").deviceNotRegistered()).isTrue();
  }

  @Test
  void receiptServerErrorIsDeliveryException() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server.expect(requestTo(BASE + "/--/api/v2/push/getReceipts")).andRespond(withServerError());
    ExpoPushGateway gateway = new ExpoPushGateway(builder, BASE, new FakeIntegrationCredentials());

    assertThatThrownBy(() -> gateway.receipts(List.of("t1"))).isInstanceOf(DeliveryException.class);
  }

  @Test
  void consoleAccessTokenIsSentAsBearer() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server
        .expect(requestTo(BASE + "/--/api/v2/push/send"))
        .andExpect(
            org.springframework.test.web.client.match.MockRestRequestMatchers.header(
                "Authorization", "Bearer expo-token"))
        .andRespond(
            withSuccess("{\"data\":{\"status\":\"ok\",\"id\":\"t\"}}", MediaType.APPLICATION_JSON));
    ExpoPushGateway gateway =
        new ExpoPushGateway(
            builder,
            BASE,
            new FakeIntegrationCredentials().secret(ExpoPushGateway.ACCESS_TOKEN, "expo-token"));

    gateway.send(Outbound.plain(NotifyChannel.PUSH, TOKEN, "t", "b"));

    server.verify();
  }

  @Test
  void probeMapsUnauthorizedToRejected() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server
        .expect(requestTo(BASE + "/--/api/v2/push/getReceipts"))
        .andRespond(
            org.springframework.test.web.client.response.MockRestResponseCreators.withStatus(
                org.springframework.http.HttpStatus.UNAUTHORIZED));
    ExpoPushGateway gateway = new ExpoPushGateway(builder, BASE, new FakeIntegrationCredentials());

    assertThat(gateway.probe().message()).isEqualTo("credentials rejected");
  }
}
