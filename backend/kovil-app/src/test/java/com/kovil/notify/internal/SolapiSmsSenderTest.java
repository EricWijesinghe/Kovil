package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.notify.api.DeliveryException;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SolapiSmsSenderTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

  private final HttpClient http = mock(HttpClient.class);
  private final SolapiSmsSender sender =
      new SolapiSmsSender(http, CLOCK, new FakeIntegrationCredentials(), "key", "secret");

  @Test
  void postsSignedDomesticMessageToSolapi() throws Exception {
    stubStatus(200);

    sender.send("+821012345678", "hello");

    HttpRequest request = capturedRequest();
    assertThat(request.uri()).isEqualTo(SolapiSmsSender.ENDPOINT);
    assertThat(request.method()).isEqualTo("POST");
    String auth = request.headers().firstValue("Authorization").orElseThrow();
    assertThat(auth)
        .startsWith("HMAC-SHA256 apiKey=key, date=2026-01-01T00:00:00Z, salt=")
        .matches(".*, signature=[0-9a-f]{64}");
  }

  @Test
  void convertsKoreanE164ToDomesticFormat() {
    assertThat(SolapiSmsSender.domestic("+821012345678")).isEqualTo("01012345678");
  }

  @Test
  void rejectsNonKoreanDestination() {
    assertThatThrownBy(() -> sender.send("+14155550100", "x"))
        .isInstanceOf(DeliveryException.class)
        .hasMessage("solapi: non-KR destination");
  }

  @Test
  void providerErrorStatusFailsDelivery() throws Exception {
    stubStatus(401);

    assertThatThrownBy(() -> sender.send("+821012345678", "x"))
        .isInstanceOf(DeliveryException.class)
        .hasMessage("solapi: status 401");
  }

  @Test
  void ioFailureFailsDelivery() throws Exception {
    doThrow(new IOException("boom")).when(http).send(any(), any());

    assertThatThrownBy(() -> sender.send("+821012345678", "x"))
        .isInstanceOf(DeliveryException.class)
        .hasMessage("solapi: IOException");
  }

  private void stubStatus(int status) throws Exception {
    @SuppressWarnings("unchecked")
    HttpResponse<String> response = mock(HttpResponse.class);
    when(response.statusCode()).thenReturn(status);
    doReturn(response).when(http).send(any(), any());
  }

  private HttpRequest capturedRequest() throws Exception {
    ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
    verify(http).send(captor.capture(), any());
    return captor.getValue();
  }
}
