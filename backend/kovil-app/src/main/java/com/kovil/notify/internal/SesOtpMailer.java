package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;

/** Email OTP through AWS SES v2. Credentials come from the default AWS chain only. */
@Component
@Profile("!local")
class SesOtpMailer {

  private static final String SUBJECT = "[KOVIL] 인증번호";
  private static final String TEXT = "인증번호는 %s 입니다. 5분 안에 입력해 주세요.";

  private final SesV2Client client;
  private final String from;

  SesOtpMailer(SesV2Client client, @Value("${kovil.notify.email.from:}") String from) {
    this.client = client;
    this.from = from;
  }

  /** Throws {@link DeliveryException} when SES rejects or is unreachable. */
  void send(String to, String code) {
    sendText(to, SUBJECT, TEXT.formatted(code));
  }

  /** Plain-text mail for auth links. Throws {@link DeliveryException} like {@link #send}. */
  void sendText(String to, String subject, String text) {
    SendEmailRequest request =
        SendEmailRequest.builder()
            .fromEmailAddress(from)
            .destination(d -> d.toAddresses(to))
            .content(
                c ->
                    c.simple(
                        s ->
                            s.subject(
                                    sub -> sub.data(subject).charset(StandardCharsets.UTF_8.name()))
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
