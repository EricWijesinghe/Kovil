package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sesv2.SesV2Client;

/** Email through AWS SES v2 in ap-northeast-2. Credentials come from the default AWS chain only. */
@Component
@ConditionalOnProperty(name = "kovil.notify.email.provider", havingValue = "ses")
class SesEmailGateway implements DeliveryGateway {

  private final SesV2Client client;
  private final String from;

  SesEmailGateway(
      @Value("${kovil.notify.email.from}") String from,
      @Value("${kovil.notify.email.region:ap-northeast-2}") String region) {
    this.from = from;
    this.client = SesV2Client.builder().region(Region.of(region)).build();
  }

  @Override
  public NotifyChannel channel() {
    return NotifyChannel.EMAIL;
  }

  @Override
  public String send(Outbound message) {
    try {
      return client
          .sendEmail(
              request ->
                  request
                      .fromEmailAddress(from)
                      .destination(d -> d.toAddresses(message.to()))
                      .content(
                          c ->
                              c.simple(
                                  s ->
                                      s.subject(sub -> sub.data(message.title()).charset("UTF-8"))
                                          .body(
                                              b ->
                                                  b.text(
                                                      t ->
                                                          t.data(message.body())
                                                              .charset("UTF-8"))))))
          .messageId();
    } catch (SdkException e) {
      throw new DeliveryException("ses: " + e.getMessage());
    }
  }
}
