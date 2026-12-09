package com.kovil.auth.internal;

import com.kovil.notify.api.DeliveryException;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;

/** Account links through AWS SES v2, same credential chain as the OTP mailer. */
@Component
@Profile("!local")
class SesAuthLinkMailer implements AuthLinkMailer {

  private final SesV2Client client;
  private final String from;

  SesAuthLinkMailer(SesV2Client client, @Value("${kovil.notify.email.from:}") String from) {
    this.client = client;
    this.from = from;
  }

  /** Throws {@link DeliveryException} when SES rejects or is unreachable. */
  @Override
  public void send(AuthLinkPurpose purpose, String to, String link) {
    String text = purpose.body() + "\n\n" + link;
    SendEmailRequest request =
        SendEmailRequest.builder()
            .fromEmailAddress(from)
            .destination(d -> d.toAddresses(to))
            .content(
                c ->
                    c.simple(
                        s ->
                            s.subject(
                                    sub ->
                                        sub.data(purpose.subject())
                                            .charset(StandardCharsets.UTF_8.name()))
                                .body(
                                    b ->
                                        b.text(
                                            t ->
                                                t.data(text)
                                                    .charset(StandardCharsets.UTF_8.name())))))
            .build();
    try {
      client.sendEmail(request);
    } catch (SdkException e) {
      throw new DeliveryException("ses: " + e.getMessage());
    }
  }
}
