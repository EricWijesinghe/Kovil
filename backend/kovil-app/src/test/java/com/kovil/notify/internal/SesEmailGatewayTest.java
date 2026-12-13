package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import com.kovil.system.api.IntegrationProbe.ProbeResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.GetAccountRequest;
import software.amazon.awssdk.services.sesv2.model.GetAccountResponse;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SendEmailResponse;
import software.amazon.awssdk.services.sesv2.model.SesV2Exception;

class SesEmailGatewayTest {

  private final SesV2Client client = mock(SesV2Client.class);
  private final FakeIntegrationCredentials credentials = new FakeIntegrationCredentials();

  @Test
  void consoleSenderAndReplyToWinOverEnv() {
    when(client.sendEmail(any(SendEmailRequest.class)))
        .thenReturn(SendEmailResponse.builder().messageId("m-1").build());
    credentials
        .text(SesEmailGateway.FROM, "help@kovil.example")
        .text(SesEmailGateway.REPLY_TO, "cs@kovil.example");
    SesEmailGateway gateway = new SesEmailGateway(client, "env@kovil.example", "", credentials);

    gateway.send(Outbound.plain(NotifyChannel.EMAIL, "a@b.example", "t", "b"));

    ArgumentCaptor<SendEmailRequest> sent = ArgumentCaptor.forClass(SendEmailRequest.class);
    verify(client).sendEmail(sent.capture());
    assertThat(sent.getValue().fromEmailAddress()).isEqualTo("help@kovil.example");
    assertThat(sent.getValue().replyToAddresses()).containsExactly("cs@kovil.example");
  }

  @Test
  void noSenderAnywhereFailsTheSendAndIsDormant() {
    SesEmailGateway gateway = new SesEmailGateway(client, "", "", credentials);

    assertThat(gateway.configured()).isFalse();
    assertThatThrownBy(
            () -> gateway.send(Outbound.plain(NotifyChannel.EMAIL, "a@b.example", "t", "b")))
        .isInstanceOf(DeliveryException.class);
  }

  @Test
  void probeUsesGetAccount() {
    when(client.getAccount(any(GetAccountRequest.class)))
        .thenReturn(GetAccountResponse.builder().sendingEnabled(true).build());
    SesEmailGateway gateway = new SesEmailGateway(client, "env@kovil.example", "", credentials);
    assertThat(gateway.probe()).isEqualTo(ProbeResult.passed());

    when(client.getAccount(any(GetAccountRequest.class)))
        .thenThrow((SesV2Exception) SesV2Exception.builder().statusCode(403).message("no").build());
    assertThat(gateway.probe()).isEqualTo(ProbeResult.rejected());
  }
}
