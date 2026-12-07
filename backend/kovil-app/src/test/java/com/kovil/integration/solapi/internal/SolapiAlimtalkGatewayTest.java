package com.kovil.integration.solapi.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class SolapiAlimtalkGatewayTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC);

  private static SolapiAlimtalkGateway gateway(RestClient.Builder builder, String pfId) {
    return new SolapiAlimtalkGateway(
        builder, "https://api.solapi.com", "key", "secret", "0212345678", pfId, CLOCK);
  }

  @Test
  void payloadCarriesTemplateCodeVariablesAndNoSmsFallback() {
    SolapiAlimtalkGateway gateway = gateway(RestClient.builder(), "PF1");
    Outbound message =
        new Outbound(
            NotifyChannel.ALIMTALK,
            "+821012345678",
            "title",
            "Order 1",
            "KA01TP-1",
            Map.of("orderNo", "1"));

    Map<String, Object> body = gateway.payload(message);

    assertThat(body.toString())
        .contains("kakaoOptions")
        .contains("templateId=KA01TP-1")
        .contains("#{orderNo}=1")
        .contains("disableSms=true")
        .contains("pfId=PF1");
  }

  @Test
  void blankPfIdFailsFastAtStartup() {
    assertThatThrownBy(() -> gateway(RestClient.builder(), " "))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void missingTemplateCodeIsDeliveryExceptionWithoutCallingSolapi() {
    SolapiAlimtalkGateway gateway = gateway(RestClient.builder(), "PF1");
    Outbound message = Outbound.plain(NotifyChannel.ALIMTALK, "+821012345678", "title", "body");

    assertThatThrownBy(() -> gateway.send(message)).isInstanceOf(DeliveryException.class);
  }

  @Test
  void providerRejectionBecomesDeliveryExceptionForFallback() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server
        .expect(requestTo("https://api.solapi.com/messages/v4/send"))
        .andRespond(withBadRequest());
    SolapiAlimtalkGateway gateway = gateway(builder, "PF1");
    Outbound message =
        new Outbound(NotifyChannel.ALIMTALK, "+821012345678", "t", "b", "KA01TP-1", Map.of());

    assertThatThrownBy(() -> gateway.send(message)).isInstanceOf(DeliveryException.class);
    server.verify();
  }

  @Test
  void kakaoVariablesUseSolapiHashKeys() {
    assertThat(SolapiAlimtalkGateway.kakaoVariables(Map.of("amount", "9000")))
        .containsExactly(Map.entry("#{amount}", "9000"));
  }
}
