package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.DeliveryException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SendEmailResponse;

class SesOtpMailerTest {

  private final SesV2Client client = mock(SesV2Client.class);
  private final SesOtpMailer mailer = new SesOtpMailer(client, "no-reply@kovil.test");

  @Test
  void sendsCodeToRecipientFromConfiguredAddress() {
    when(client.sendEmail(any(SendEmailRequest.class)))
        .thenReturn(SendEmailResponse.builder().messageId("m1").build());

    mailer.send("buyer@example.com", "123456");

    SendEmailRequest request = capturedRequest();
    assertThat(request.fromEmailAddress()).isEqualTo("no-reply@kovil.test");
    assertThat(request.destination().toAddresses()).containsExactly("buyer@example.com");
    assertThat(request.content().simple().body().text().data()).contains("123456");
  }

  @Test
  void sdkFailureBecomesDeliveryException() {
    when(client.sendEmail(any(SendEmailRequest.class)))
        .thenThrow(SdkException.builder().message("throttled").build());

    assertThatThrownBy(() -> mailer.send("buyer@example.com", "123456"))
        .isInstanceOf(DeliveryException.class)
        .hasMessageContaining("throttled");
  }

  private SendEmailRequest capturedRequest() {
    ArgumentCaptor<SendEmailRequest> captor = ArgumentCaptor.forClass(SendEmailRequest.class);
    Mockito.verify(client).sendEmail(captor.capture());
    return captor.getValue();
  }
}
