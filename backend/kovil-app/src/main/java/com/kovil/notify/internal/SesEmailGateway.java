package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import com.kovil.shared.http.OutboundTimeouts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;

/**
 * Email through AWS SES v2 in ap-northeast-2. Plain messages use simple content; messages with an
 * HTML part or a List-Unsubscribe link go out as raw MIME. Credentials come from the default chain.
 */
@Component
@ConditionalOnProperty(name = "kovil.notify.email.provider", havingValue = "ses")
class SesEmailGateway implements DeliveryGateway {

  private final SesV2Client client;
  private final String from;
  private final String configurationSet;

  SesEmailGateway(
      @Value("${kovil.notify.email.from}") String from,
      @Value("${kovil.notify.email.region:ap-northeast-2}") String region,
      @Value("${kovil.notify.email.configuration-set:}") String configurationSet) {
    this.from = from;
    this.configurationSet = configurationSet.isBlank() ? null : configurationSet;
    this.client =
        SesV2Client.builder()
            .region(Region.of(region))
            .overrideConfiguration(OutboundTimeouts.sdk(OutboundTimeouts.SDK_ATTEMPT))
            .build();
  }

  @Override
  public NotifyChannel channel() {
    return NotifyChannel.EMAIL;
  }

  @Override
  public String send(Outbound message) {
    SendEmailRequest.Builder request =
        SendEmailRequest.builder()
            .fromEmailAddress(from)
            .destination(d -> d.toAddresses(message.to()))
            .configurationSetName(configurationSet);
    if (message.html() == null && message.listUnsubscribeUrl() == null) {
      request.content(
          c ->
              c.simple(
                  s ->
                      s.subject(sub -> sub.data(message.title()).charset("UTF-8"))
                          .body(b -> b.text(t -> t.data(message.body()).charset("UTF-8")))));
    } else {
      String mime = MimeMessages.build(from, message);
      request.content(c -> c.raw(r -> r.data(SdkBytes.fromUtf8String(mime))));
    }
    try {
      return client.sendEmail(request.build()).messageId();
    } catch (SdkException e) {
      throw new DeliveryException("ses: " + e.getMessage());
    }
  }
}
