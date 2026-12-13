package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import com.kovil.shared.http.OutboundTimeouts;
import com.kovil.system.api.IntegrationCredentials;
import com.kovil.system.api.IntegrationProbe;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.GetAccountRequest;
import software.amazon.awssdk.services.sesv2.model.GetAccountResponse;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;
import software.amazon.awssdk.services.sesv2.model.SesV2Exception;

/**
 * Email through AWS SES v2 in ap-northeast-2. Plain messages use simple content; messages with an
 * HTML part or a List-Unsubscribe link go out as raw MIME. Credentials come from the default chain.
 * Sender, reply-to and configuration set come from the developer console first, env second, read
 * per send. Also the {@code email} Test-connection probe (SES GetAccount).
 */
@Component
@ConditionalOnProperty(name = "kovil.notify.email.provider", havingValue = "ses")
class SesEmailGateway implements DeliveryGateway, IntegrationProbe {

  static final String VENDOR = "email";
  static final String FROM = "integrations.email.from";
  static final String REPLY_TO = "integrations.email.reply_to";
  static final String CONFIGURATION_SET = "integrations.email.configuration_set";

  private final SesV2Client client;
  private final String envFrom;
  private final String envConfigurationSet;
  private final IntegrationCredentials credentials;

  @Autowired
  SesEmailGateway(
      @Value("${kovil.notify.email.from:}") String from,
      @Value("${kovil.notify.email.region:ap-northeast-2}") String region,
      @Value("${kovil.notify.email.configuration-set:}") String configurationSet,
      IntegrationCredentials credentials) {
    this(
        SesV2Client.builder()
            .region(Region.of(region))
            .overrideConfiguration(OutboundTimeouts.sdk(OutboundTimeouts.SDK_ATTEMPT))
            .build(),
        from,
        configurationSet,
        credentials);
  }

  SesEmailGateway(
      SesV2Client client,
      String from,
      String configurationSet,
      IntegrationCredentials credentials) {
    this.client = client;
    this.envFrom = from == null || from.isBlank() ? null : from;
    this.envConfigurationSet =
        configurationSet == null || configurationSet.isBlank() ? null : configurationSet;
    this.credentials = credentials;
  }

  private String from() {
    return credentials
        .text(FROM)
        .or(() -> Optional.ofNullable(envFrom))
        .orElseThrow(() -> new DeliveryException("ses: sender address not configured"));
  }

  @Override
  public String vendor() {
    return VENDOR;
  }

  @Override
  public boolean configured() {
    return credentials.enabled(VENDOR) && (credentials.text(FROM).isPresent() || envFrom != null);
  }

  @Override
  public ProbeResult probe() {
    if (!configured()) {
      return ProbeResult.notConfigured();
    }
    try {
      GetAccountResponse account = client.getAccount(GetAccountRequest.builder().build());
      return account.sendingEnabled() == Boolean.FALSE
          ? new ProbeResult(false, "sending paused by SES")
          : ProbeResult.passed();
    } catch (SesV2Exception e) {
      int status = e.statusCode();
      return status == 401 || status == 403 ? ProbeResult.rejected() : ProbeResult.unreachable();
    } catch (SdkException e) {
      return ProbeResult.unreachable();
    }
  }

  @Override
  public NotifyChannel channel() {
    return NotifyChannel.EMAIL;
  }

  @Override
  public String send(Outbound message) {
    String from = from();
    SendEmailRequest.Builder request =
        SendEmailRequest.builder()
            .fromEmailAddress(from)
            .destination(d -> d.toAddresses(message.to()))
            .configurationSetName(credentials.text(CONFIGURATION_SET).orElse(envConfigurationSet));
    credentials.text(REPLY_TO).ifPresent(request::replyToAddresses);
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
